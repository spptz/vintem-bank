package br.com.vintembank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.config.VintemProperties;
import br.com.vintembank.dto.ExtratoResponse;
import br.com.vintembank.dto.ExtratoResponse.Contraparte;
import br.com.vintembank.dto.ExtratoResponse.Item;
import br.com.vintembank.dto.ExtratoResponse.Periodo;
import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.TipoLancamento;
import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.LinhaDoExtrato;

@Service
public class ExtratoService {

	static final int TAMANHO_MAXIMO = 100;

	private final ContaRepository contas;
	private final LancamentoRepository lancamentos;
	private final VintemProperties geral;
	private final Clock relogio;

	public ExtratoService(ContaRepository contas, LancamentoRepository lancamentos, VintemProperties geral,
			Clock relogio) {
		this.contas = contas;
		this.lancamentos = lancamentos;
		this.geral = geral;
		this.relogio = relogio;
	}

	/**
	 * O extrato da conta do usuário logado.
	 *
	 * @param categoria null para todas
	 * @param pagina começa em 1, como o usuário conta. O Spring Data conta a partir de 0,
	 *               então a conversão acontece num lugar só: PageRequest.of(pagina - 1, ...).
	 */
	@Transactional(readOnly = true)
	public ExtratoResponse consultar(Long usuarioId, LocalDate inicio, LocalDate fim, Categoria categoria, int pagina,
			int tamanho) {
		Long contaId = contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		return consultarConta(contaId, inicio, fim, categoria, pagina, tamanho);
	}

	/** O extrato de uma conta qualquer. Só para quem já conferiu que pode vê-la (o painel de administração). */
	@Transactional(readOnly = true)
	public ExtratoResponse consultarConta(Long contaId, LocalDate inicio, LocalDate fim, Categoria categoria,
			int pagina, int tamanho) {
		validarPaginacao(pagina, tamanho);
		ZoneId fuso = geral.fusoHorario();
		// "Hoje" é o dia em Brasília, não em UTC: às 22h do dia 18 em Brasília, em UTC já é dia 19.
		PeriodoDoExtrato periodo = PeriodoDoExtrato.resolver(inicio, fim, LocalDate.ofInstant(relogio.instant(), fuso));
		Page<LinhaDoExtrato> linhas = lancamentos.extrato(contaId, periodo.inicioEm(fuso),
				periodo.fimExclusivoEm(fuso), categoria, PageRequest.of(pagina - 1, tamanho));

		List<Item> itens = linhas.getContent().stream().map(ExtratoService::paraItem).toList();
		return new ExtratoResponse(itens, pagina, tamanho, linhas.getTotalElements(), linhas.getTotalPages(),
				new Periodo(periodo.inicio(), periodo.fim()));
	}

	/**
	 * Todos os lançamentos da conta, sem período nem paginação, para o usuário baixar os próprios dados.
	 * Pageable.unpaged(): a mesma consulta do extrato, sem LIMIT e sem a contagem do total.
	 */
	@Transactional(readOnly = true)
	public List<Item> historicoCompleto(Long contaId) {
		Instant fimExclusivo = relogio.instant().plusSeconds(1);
		return lancamentos.extrato(contaId, Instant.EPOCH, fimExclusivo, null, Pageable.unpaged())
				.map(ExtratoService::paraItem).getContent();
	}

	/** Monta a descrição e escolhe quem é "a outra pessoa" de cada lançamento. */
	private static Item paraItem(LinhaDoExtrato linha) {
		if (linha.tipoTransacao() == TipoTransacao.DEPOSITO) {
			return item(linha, "Depósito", null);
		}
		if (linha.tipoTransacao() == TipoTransacao.ESTORNO) {
			// No estorno, a origem é quem devolveu e o destino, quem tinha enviado a transferência.
			return linha.tipo() == TipoLancamento.CREDITO
					? item(linha, "Estorno da transferência para " + linha.nomeOrigem(),
							new Contraparte(linha.nomeOrigem(), linha.contaOrigem()))
					: item(linha, "Estorno da transferência de " + linha.nomeDestino(),
							new Contraparte(linha.nomeDestino(), linha.contaDestino()));
		}
		// "Pix enviado", mas "Transferência enviada".
		if (linha.tipo() == TipoLancamento.DEBITO) {
			return item(linha, (linha.viaPix() ? "Pix enviado para " : "Transferência enviada para ") + linha.nomeDestino(),
					new Contraparte(linha.nomeDestino(), linha.contaDestino()));
		}
		return item(linha, (linha.viaPix() ? "Pix recebido de " : "Transferência recebida de ") + linha.nomeOrigem(),
				new Contraparte(linha.nomeOrigem(), linha.contaOrigem()));
	}

	private static Item item(LinhaDoExtrato linha, String descricao, Contraparte contraparte) {
		Categoria categoria = linha.tipo() == TipoLancamento.CREDITO ? null
				: Objects.requireNonNullElse(linha.categoria(), Categoria.OUTROS);
		return new Item(linha.lancamentoId(), linha.transacaoId(), linha.dataHora(), linha.tipo(), descricao,
				linha.valor(), linha.saldoApos(), contraparte, linha.comentario(), categoria);
	}

	private static void validarPaginacao(int pagina, int tamanho) {
		if (pagina < 1) {
			throw new RequisicaoInvalidaException("A página começa em 1.");
		}
		if (tamanho < 1 || tamanho > TAMANHO_MAXIMO) {
			throw new RequisicaoInvalidaException("O tamanho da página deve ser de 1 a " + TAMANHO_MAXIMO + ".");
		}
	}

}

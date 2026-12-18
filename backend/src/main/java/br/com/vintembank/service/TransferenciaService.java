package br.com.vintembank.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.config.TransferenciaProperties;
import br.com.vintembank.config.VintemProperties;
import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.TransacaoRepository;
import br.com.vintembank.util.Dinheiro;

@Service
public class TransferenciaService {

	private static final Logger log = LoggerFactory.getLogger(TransferenciaService.class);

	private final ContaRepository contas;
	private final TransacaoRepository transacoes;
	private final LancamentoRepository lancamentos;
	private final TransferenciaProperties regras;
	private final VintemProperties geral;
	private final Clock relogio;

	public TransferenciaService(ContaRepository contas, TransacaoRepository transacoes,
			LancamentoRepository lancamentos, TransferenciaProperties regras, VintemProperties geral, Clock relogio) {
		this.contas = contas;
		this.transacoes = transacoes;
		this.lancamentos = lancamentos;
		this.regras = regras;
		this.geral = geral;
		this.relogio = relogio;
	}

	/**
	 * Transfere da conta do usuário logado para a conta de destino.
	 *
	 * @Transactional: tudo abaixo é uma transação só no banco. Se qualquer passo lançar uma exceção
	 * (inclusive no meio, depois do débito), o banco desfaz tudo: ou a transferência acontece inteira,
	 * ou não acontece.
	 *
	 * READ_COMMITTED: as consultas enxergam o que outras transações já confirmaram. Isso importa para
	 * achar uma chave de idempotência recém-gravada e para somar o que já saiu da conta esta noite.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ResultadoIdempotente<ComprovanteTransferenciaResponse> transferir(Long usuarioId, String numeroDestino,
			BigDecimal valorPedido, String chaveIdempotencia) {

		BigDecimal valor = valorPedido.setScale(2, RoundingMode.UNNECESSARY);

		// 1. Descobre os ids das duas contas, ainda sem travar nada.
		Long origemId = contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		Long destinoId = contas.idPorNumero(numeroDestino)
				.orElseThrow(() -> new RegraDeNegocioException("Conta de destino não encontrada."));
		if (origemId.equals(destinoId)) {
			throw new RegraDeNegocioException("Não é possível transferir para a própria conta.");
		}

		// 2. Trava as duas contas, sempre em ordem crescente de id (veja travarEmOrdem).
		ContasTravadas travadas = travarEmOrdem(origemId, destinoId);
		Conta origem = travadas.origem();
		Conta destino = travadas.destino();

		// 3. Chave já usada? Devolve o comprovante original, sem transferir de novo.
		Optional<Transacao> anterior = transacoes.findByChaveIdempotencia(chaveIdempotencia);
		if (anterior.isPresent()) {
			return repeticao(anterior.get(), origem, destino, valor);
		}

		// 4. Regras de negócio. Nenhuma delas altera nada; se uma falhar, nada foi mexido.
		origem.garantirQuePodeMovimentar();
		destino.garantirQuePodeReceber();
		origem.garantirSaldoSuficiente(valor);
		Instant agora = Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
		verificarLimiteNoturno(origem, valor, agora);

		// 5. Movimenta e registra: 1 transação e 2 lançamentos.
		origem.debitar(valor);
		destino.creditar(valor);
		Transacao transacao = transacoes.save(
				Transacao.transferencia(origem, destino, valor, agora, chaveIdempotencia));
		lancamentos.save(Lancamento.debito(transacao, origem, valor));
		lancamentos.save(Lancamento.credito(transacao, destino, valor));

		log.info("Transferência: transação {}, conta {} → conta {}", transacao.getId(), origem.getId(),
				destino.getId());
		return ResultadoIdempotente.novo(ComprovanteTransferenciaResponse.de(transacao));
	}

	/**
	 * Por que a ordem importa: se a Maria (conta 1) transfere para o João (conta 2) no mesmo instante
	 * em que o João transfere para a Maria, e cada requisição travasse primeiro a própria conta,
	 * uma travaria a 1 e esperaria a 2, enquanto a outra travaria a 2 e esperaria a 1. Ficariam
	 * esperando uma pela outra para sempre: um deadlock. O MySQL detectaria e cancelaria uma delas.
	 *
	 * Travando sempre o menor id primeiro, as duas disputam a conta 1; uma espera a outra terminar,
	 * e o ciclo nunca se forma.
	 */
	private ContasTravadas travarEmOrdem(Long origemId, Long destinoId) {
		boolean origemPrimeiro = origemId < destinoId;
		Conta primeira = travar(origemPrimeiro ? origemId : destinoId);
		Conta segunda = travar(origemPrimeiro ? destinoId : origemId);
		return origemPrimeiro ? new ContasTravadas(primeira, segunda) : new ContasTravadas(segunda, primeira);
	}

	private Conta travar(Long contaId) {
		return contas.travarPorId(contaId)
				.orElseThrow(() -> new IllegalStateException("Conta " + contaId + " sumiu durante a transferência."));
	}

	/**
	 * Das 20h às 6h, a soma do que sai da conta na mesma noite não pode passar do limite.
	 * A soma é feita com a conta de origem travada, então duas transferências simultâneas
	 * não conseguem, juntas, passar do limite.
	 */
	private void verificarLimiteNoturno(Conta origem, BigDecimal valor, Instant agora) {
		JanelaNoturna janela = regras.janelaNoturna(geral.fusoHorario());
		Optional<Instant> inicioDaNoite = janela.inicioDaNoiteAtual(agora);
		if (inicioDaNoite.isEmpty()) {
			return; // de dia, só o saldo limita
		}

		BigDecimal jaEnviado = transacoes.somarEnviadoDesde(origem.getId(), inicioDaNoite.get());
		BigDecimal disponivel = regras.limiteNoturno().subtract(jaEnviado).max(BigDecimal.ZERO);
		if (valor.compareTo(disponivel) > 0) {
			throw new RegraDeNegocioException("Entre %dh e %dh, a soma das transferências é limitada a %s por noite. "
					.formatted(janela.horaDeInicio(), janela.horaDeFim(), Dinheiro.formatar(regras.limiteNoturno()))
					+ "Você ainda pode transferir %s até as %dh."
							.formatted(Dinheiro.formatar(disponivel), janela.horaDeFim()));
		}
	}

	private ResultadoIdempotente<ComprovanteTransferenciaResponse> repeticao(Transacao anterior, Conta origem,
			Conta destino, BigDecimal valor) {
		if (!anterior.ehAMesmaTransferencia(origem, destino, valor)) {
			throw new ConflitoException("Esta chave de idempotência já foi usada em outra operação, com dados "
					+ "diferentes. Gere uma chave nova para cada operação.");
		}
		log.info("Transferência repetida com a mesma chave: devolvendo a transação {}", anterior.getId());
		return ResultadoIdempotente.repeticao(ComprovanteTransferenciaResponse.de(anterior));
	}

	private record ContasTravadas(Conta origem, Conta destino) {
	}

}

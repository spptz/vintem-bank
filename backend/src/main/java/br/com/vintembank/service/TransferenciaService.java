package br.com.vintembank.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.repository.CategoriaRepository;
import br.com.vintembank.repository.ChavePixRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.TransacaoRepository;
import br.com.vintembank.service.LimiteDeTransferencia.Situacao;
import br.com.vintembank.util.Dinheiro;

@Service
public class TransferenciaService {

	private static final Logger log = LoggerFactory.getLogger(TransferenciaService.class);

	private final ContaRepository contas;
	private final TransacaoRepository transacoes;
	private final LancamentoRepository lancamentos;
	private final LimiteDeTransferencia limites;
	private final ChavePixRepository chavesPix;
	private final CategoriaRepository categorias;
	private final NotificacaoService notificacoes;
	private final Clock relogio;

	public TransferenciaService(ContaRepository contas, TransacaoRepository transacoes,
			LancamentoRepository lancamentos, LimiteDeTransferencia limites, ChavePixRepository chavesPix,
			CategoriaRepository categorias, NotificacaoService notificacoes, Clock relogio) {
		this.contas = contas;
		this.transacoes = transacoes;
		this.lancamentos = lancamentos;
		this.limites = limites;
		this.chavesPix = chavesPix;
		this.categorias = categorias;
		this.notificacoes = notificacoes;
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
			BigDecimal valorPedido, String comentario, Categoria categoria, String chaveIdempotencia) {
		return executar(usuarioId, numeroDestino, valorPedido, comentario, categoria, chaveIdempotencia, null);
	}

	/**
	 * Transfere para o dono de uma chave Pix. O dinheiro vai para a conta que a pessoa conferiu na tela;
	 * a chave precisa continuar sendo daquela conta no momento da transferência.
	 *
	 * Entre a consulta e a confirmação, o dono poderia excluir a chave, e outra pessoa cadastrá-la. Usar só
	 * a chave mandaria o dinheiro para alguém que não apareceu na tela.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ResultadoIdempotente<ComprovanteTransferenciaResponse> transferirPorPix(Long usuarioId, TipoChavePix tipo,
			String chave, String contaConfirmada, BigDecimal valorPedido, String comentario,
			Categoria categoria, String chaveIdempotencia) {
		return executar(usuarioId, contaConfirmada, valorPedido, comentario, categoria, chaveIdempotencia,
				new Pix(tipo, tipo.normalizar(chave)));
	}

	private record Pix(TipoChavePix tipo, String valor) {
	}

	/**
	 * @param categoria null se a pessoa não escolheu; não faz parte da transação, só da anotação de quem envia
	 * @param pix       a chave usada, ou null numa transferência pelo número da conta
	 */
	private ResultadoIdempotente<ComprovanteTransferenciaResponse> executar(Long usuarioId, String numeroDestino,
			BigDecimal valorPedido, String comentario, Categoria categoria, String chaveIdempotencia, Pix pix) {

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
			return repeticao(anterior.get(), origem, destino, valor, comentario);
		}

		// 4. Regras de negócio. Nenhuma delas altera nada; se uma falhar, nada foi mexido.
		// A chave Pix só é conferida aqui, depois da idempotência: repetir um Pix que já deu certo precisa
		// devolver o comprovante, mesmo que a chave tenha sido excluída nesse meio-tempo.
		if (pix != null) {
			conferirChave(pix, destino);
		}
		origem.garantirQuePodeMovimentar();
		destino.garantirQuePodeReceber();
		origem.garantirSaldoSuficiente(valor);
		Instant agora = Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
		verificarLimite(origem, valor, agora);

		// 5. Movimenta e registra: 1 transação e 2 lançamentos.
		origem.debitar(valor);
		destino.creditar(valor);
		Transacao transacao = transacoes.save(
				Transacao.transferencia(origem, destino, valor, agora, chaveIdempotencia, pix != null, comentario));
		lancamentos.save(Lancamento.debito(transacao, origem, valor));
		lancamentos.save(Lancamento.credito(transacao, destino, valor));
		if (categoria != null) {
			categorias.definir(transacao.getId(), categoria.name());
		}
		notificacoes.dinheiroRecebido(transacao);

		log.info("Transferência: transação {}, conta {} → conta {}", transacao.getId(), origem.getId(),
				destino.getId());
		return ResultadoIdempotente.novo(ComprovanteTransferenciaResponse.de(transacao,
				Objects.requireNonNullElse(categoria, Categoria.OUTROS)));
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

	/** A mesma resposta se a chave sumiu ou se é de outra conta, para não servir de busca disfarçada. */
	private void conferirChave(Pix pix, Conta destino) {
		boolean continuaDela = chavesPix.contaDaChave(pix.tipo(), pix.valor())
				.filter(destino.getId()::equals).isPresent();
		if (!continuaDela) {
			throw new ConflitoException("Esta chave Pix mudou. Busque de novo e confira quem vai receber.");
		}
	}

	/**
	 * A soma do que sai da conta no mesmo período (dia ou noite) não pode passar do limite.
	 * A soma é feita com a conta de origem travada, então duas transferências simultâneas
	 * não conseguem, juntas, passar do limite.
	 */
	private void verificarLimite(Conta origem, BigDecimal valor, Instant agora) {
		Situacao situacao = limites.situacao(origem, agora);
		if (valor.compareTo(situacao.disponivel()) <= 0) {
			return;
		}
		JanelaNoturna janela = limites.janela();
		String limite = Dinheiro.formatar(situacao.limite());
		String disponivel = Dinheiro.formatar(situacao.disponivel());
		throw new RegraDeNegocioException(situacao.noite()
				? "Entre %dh e %dh, a soma das transferências é limitada a %s por noite. Você ainda pode transferir %s até as %dh."
						.formatted(janela.horaDeInicio(), janela.horaDeFim(), limite, disponivel, janela.horaDeFim())
				: "Seu limite é de %s por dia, das %dh às %dh. Você ainda pode transferir %s hoje."
						.formatted(limite, janela.horaDeFim(), janela.horaDeInicio(), disponivel));
	}

	private ResultadoIdempotente<ComprovanteTransferenciaResponse> repeticao(Transacao anterior, Conta origem,
			Conta destino, BigDecimal valor, String comentario) {
		if (!anterior.ehAMesmaTransferencia(origem, destino, valor, comentario)) {
			throw new ConflitoException("Esta chave de idempotência já foi usada em outra operação, com dados "
					+ "diferentes. Gere uma chave nova para cada operação.");
		}
		log.info("Transferência repetida com a mesma chave: devolvendo a transação {}", anterior.getId());
		// A categoria não entra na comparação: a pessoa pode tê-la trocado depois. Vale a que está gravada.
		return ResultadoIdempotente.repeticao(ComprovanteTransferenciaResponse.de(anterior,
				categorias.daTransacao(anterior.getId()).orElse(Categoria.OUTROS)));
	}

	private record ContasTravadas(Conta origem, Conta destino) {
	}

}

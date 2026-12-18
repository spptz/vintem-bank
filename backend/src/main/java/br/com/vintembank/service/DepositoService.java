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

import br.com.vintembank.config.DepositoProperties;
import br.com.vintembank.dto.ComprovanteDepositoResponse;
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
public class DepositoService {

	private static final Logger log = LoggerFactory.getLogger(DepositoService.class);

	private final ContaRepository contas;
	private final TransacaoRepository transacoes;
	private final LancamentoRepository lancamentos;
	private final DepositoProperties regras;
	private final Clock relogio;

	public DepositoService(ContaRepository contas, TransacaoRepository transacoes,
			LancamentoRepository lancamentos, DepositoProperties regras, Clock relogio) {
		this.contas = contas;
		this.transacoes = transacoes;
		this.lancamentos = lancamentos;
		this.regras = regras;
		this.relogio = relogio;
	}

	/**
	 * Deposita na conta do usuário logado.
	 *
	 * 1. Trava a conta (SELECT ... FOR UPDATE). Depósitos simultâneos na mesma conta passam um de cada vez,
	 *    e nenhum saldo é calculado em cima de um valor velho.
	 * 2. Se a chave de idempotência já foi usada, devolve o comprovante original em vez de depositar de novo.
	 *    Como a conta está travada, uma repetição simultânea espera a primeira terminar e então a encontra.
	 * 3. Aplica as regras (conta ativa, teto), credita e grava a transação e o lançamento.
	 *
	 * Tudo numa transação só: se qualquer passo falhar, nada é gravado.
	 *
	 * READ_COMMITTED: cada consulta enxerga o que já foi confirmado no banco até aquele momento.
	 * No padrão do MySQL (REPEATABLE READ), a transação veria uma "foto" tirada na sua primeira leitura,
	 * e poderia não enxergar a transação que outra requisição acabou de gravar com a mesma chave.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ResultadoIdempotente<ComprovanteDepositoResponse> depositar(Long usuarioId, BigDecimal valorPedido, String chaveIdempotencia) {
		BigDecimal valor = valorPedido.setScale(2, RoundingMode.UNNECESSARY); // 150 vira 150.00
		Conta conta = contas.travarPorUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));

		Optional<Transacao> anterior = transacoes.findByChaveIdempotencia(chaveIdempotencia);
		if (anterior.isPresent()) {
			return repeticao(anterior.get(), conta, valor);
		}

		conta.garantirQuePodeMovimentar();
		if (valor.compareTo(regras.valorMaximo()) > 0) {
			throw new RegraDeNegocioException(
					"O valor máximo por depósito é " + Dinheiro.formatar(regras.valorMaximo()) + ".");
		}

		conta.creditar(valor);
		// O MySQL guarda até microssegundos. Cortando aqui, a resposta da 1ª vez e a de uma repetição
		// (lida do banco) mostram exatamente o mesmo horário.
		Instant agora = Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
		Transacao transacao = transacoes.save(Transacao.deposito(conta, valor, agora, chaveIdempotencia));
		Lancamento lancamento = lancamentos.save(Lancamento.credito(transacao, conta, valor));

		log.info("Depósito: transação {}, conta {}", transacao.getId(), conta.getId());
		return ResultadoIdempotente.novo(ComprovanteDepositoResponse.de(transacao, lancamento));
	}

	private ResultadoIdempotente<ComprovanteDepositoResponse> repeticao(Transacao anterior, Conta conta, BigDecimal valor) {
		if (!anterior.ehOMesmoDeposito(conta, valor)) {
			throw new ConflitoException("Esta chave de idempotência já foi usada em outra operação, com dados "
					+ "diferentes. Gere uma chave nova para cada operação.");
		}
		Lancamento lancamento = lancamentos.findByTransacaoIdAndContaId(anterior.getId(), conta.getId())
				.orElseThrow();
		log.info("Depósito repetido com a mesma chave: devolvendo a transação {}", anterior.getId());
		return ResultadoIdempotente.repeticao(ComprovanteDepositoResponse.de(anterior, lancamento));
	}

}

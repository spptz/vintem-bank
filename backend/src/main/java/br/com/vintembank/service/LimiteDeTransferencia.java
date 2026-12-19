package br.com.vintembank.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Component;

import br.com.vintembank.config.TransferenciaProperties;
import br.com.vintembank.config.VintemProperties;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.repository.TransacaoRepository;

/**
 * Quanto uma conta ainda pode transferir agora. É a mesma conta para a tela de limites e para a transferência,
 * então o que a pessoa vê é sempre o que vai valer.
 *
 * - De dia (6h às 20h): o limite diário da conta, que a pessoa ajusta.
 * - De noite (20h às 6h): o limite noturno do banco, ou o da conta, se for menor. Quem baixou o limite para
 *   se proteger não pode ficar mais exposto justo de noite.
 *
 * Cada período tem a sua soma: o que saiu de dia não conta à noite, e vice-versa.
 */
@Component
public class LimiteDeTransferencia {

	private final TransacaoRepository transacoes;
	private final TransferenciaProperties regras;
	private final JanelaNoturna janela;

	public LimiteDeTransferencia(TransacaoRepository transacoes, TransferenciaProperties regras,
			VintemProperties geral) {
		this.transacoes = transacoes;
		this.regras = regras;
		this.janela = regras.janelaNoturna(geral.fusoHorario());
	}

	public record Situacao(boolean noite, BigDecimal limite, BigDecimal usado) {

		/** Pode já ter usado mais do que o limite, se ele foi diminuído no meio do período. */
		public BigDecimal disponivel() {
			return limite.subtract(usado).max(BigDecimal.ZERO);
		}

	}

	public Situacao situacao(Conta conta, Instant agora) {
		BigDecimal limiteDaConta = conta.limiteDiarioEm(agora);
		Optional<Instant> inicioDaNoite = janela.inicioDaNoiteAtual(agora);
		boolean noite = inicioDaNoite.isPresent();

		BigDecimal limite = noite ? limiteDaConta.min(regras.limiteNoturno()) : limiteDaConta;
		Instant inicio = inicioDaNoite.orElseGet(() -> janela.inicioDoDiaAtual(agora));
		return new Situacao(noite, limite, transacoes.somarEnviadoDesde(conta.getId(), inicio));
	}

	public JanelaNoturna janela() {
		return janela;
	}

}

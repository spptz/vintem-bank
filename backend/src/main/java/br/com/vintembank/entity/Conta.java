package br.com.vintembank.entity;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.util.Dinheiro;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "conta")
public class Conta {

	/** O mesmo valor padrão da migration V7, para as contas que já existiam. */
	private static final BigDecimal LIMITE_INICIAL = new BigDecimal("20000.00");

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false, updatable = false)
	private Usuario usuario;

	/** Formato 000000-0: seis dígitos e um dígito verificador. */
	@Column(nullable = false, length = 20, updatable = false)
	private String numero;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal saldo;

	// No MySQL, o Hibernate esperaria uma coluna do tipo ENUM. A nossa é VARCHAR, então avisamos.
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private StatusConta status;

	/** Quanto pode sair das 6h às 20h. Use limiteDiarioEm: um aumento pedido pode já estar valendo. */
	@Column(name = "limite_diario", nullable = false, precision = 19, scale = 2)
	private BigDecimal limiteDiario;

	@Column(name = "limite_solicitado", precision = 19, scale = 2)
	private BigDecimal limiteSolicitado;

	@Column(name = "limite_vale_em")
	private Instant limiteValeEm;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Conta() {
	}

	public Conta(Usuario usuario, String numero) {
		this.usuario = usuario;
		this.numero = numero;
		this.saldo = new BigDecimal("0.00");
		this.status = StatusConta.ATIVA;
		this.limiteDiario = LIMITE_INICIAL;
	}

	public Long getId() {
		return id;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public String getNumero() {
		return numero;
	}

	public BigDecimal getSaldo() {
		return saldo;
	}

	public StatusConta getStatus() {
		return status;
	}

	public BigDecimal getLimiteSolicitado() {
		return limiteSolicitado;
	}

	// ---------- limite diário ----------

	public BigDecimal limiteDiarioEm(Instant agora) {
		boolean aumentoJaVale = limiteValeEm != null && !agora.isBefore(limiteValeEm);
		return aumentoJaVale ? limiteSolicitado : limiteDiario;
	}

	/** Quando um aumento pedido passa a valer, ou vazio se não há nenhum esperando. */
	public Optional<Instant> aumentoPendenteEm(Instant agora) {
		return Optional.ofNullable(limiteValeEm).filter(agora::isBefore);
	}

	/** Até o limite atual, vale na hora e cancela um aumento pendente. Acima dele, só depois da espera. */
	public void definirLimiteDiario(BigDecimal novo, Instant agora, Duration espera) {
		BigDecimal atual = limiteDiarioEm(agora);
		if (novo.compareTo(atual) > 0) {
			limiteDiario = atual;
			limiteSolicitado = novo;
			limiteValeEm = agora.plus(espera);
		} else {
			limiteDiario = novo;
			limiteSolicitado = null;
			limiteValeEm = null;
		}
	}

	// ---------- regras de movimentação ----------
	// Os services chamam primeiro as verificações (garantir...), que dão mensagens claras ao usuário.
	// creditar e debitar conferem de novo, como última defesa contra um bug que pule a verificação.

	/** Conta BLOQUEADA ainda pode ser consultada, mas não movimenta dinheiro. ENCERRADA, nada. */
	public void garantirQuePodeMovimentar() {
		switch (status) {
		case ATIVA -> {
			// tudo certo
		}
		case BLOQUEADA -> throw new RegraDeNegocioException(
				"Sua conta está bloqueada. Depósitos e transferências estão suspensos.");
		case ENCERRADA -> throw new RegraDeNegocioException("Esta conta foi encerrada.");
		}
	}

	/** Para a conta de destino: não diz o motivo, para não expor a situação da conta de outra pessoa. */
	public void garantirQuePodeReceber() {
		if (status != StatusConta.ATIVA) {
			throw new RegraDeNegocioException("A conta de destino não pode receber transferências no momento.");
		}
	}

	public void garantirSaldoSuficiente(BigDecimal valor) {
		if (saldo.compareTo(valor) < 0) {
			throw new RegraDeNegocioException("Saldo insuficiente. Seu saldo disponível é " + Dinheiro.formatar(saldo) + ".");
		}
	}

	/** Soma um valor ao saldo. */
	public void creditar(BigDecimal valor) {
		exigirAtivaEValorPositivo(valor);
		saldo = saldo.add(valor);
	}

	/** Tira um valor do saldo. O saldo nunca fica negativo (e o CHECK do banco garante isso também). */
	public void debitar(BigDecimal valor) {
		exigirAtivaEValorPositivo(valor);
		if (saldo.compareTo(valor) < 0) {
			throw new IllegalStateException("Débito maior que o saldo na conta " + id + ".");
		}
		saldo = saldo.subtract(valor);
	}

	private void exigirAtivaEValorPositivo(BigDecimal valor) {
		if (status != StatusConta.ATIVA) {
			throw new IllegalStateException("Movimentação em conta não ativa: " + id + ".");
		}
		if (valor == null || valor.signum() <= 0) {
			throw new IllegalArgumentException("O valor precisa ser positivo.");
		}
	}

	/**
	 * Encerra a conta a pedido do dono. Com saldo, não pode: o dinheiro ficaria preso.
	 * Bloqueada também não: o bloqueio existe para alguém analisar a conta, e encerrar seria escapar dele.
	 */
	public void encerrar() {
		switch (status) {
		case ATIVA -> {
			// tudo certo
		}
		case BLOQUEADA -> throw new RegraDeNegocioException(
				"Sua conta está bloqueada e não pode ser encerrada no momento.");
		case ENCERRADA -> throw new RegraDeNegocioException("Esta conta já foi encerrada.");
		}
		if (saldo.signum() != 0) {
			throw new RegraDeNegocioException("Para encerrar a conta, o saldo precisa estar zerado. Seu saldo é "
					+ Dinheiro.formatar(saldo) + ".");
		}
		status = StatusConta.ENCERRADA;
	}

	// ---------- administração ----------

	public void bloquear() {
		switch (status) {
		case ATIVA -> status = StatusConta.BLOQUEADA;
		case BLOQUEADA -> throw new RegraDeNegocioException("Esta conta já está bloqueada.");
		case ENCERRADA -> throw new RegraDeNegocioException("Esta conta foi encerrada.");
		}
	}

	public void desbloquear() {
		if (status != StatusConta.BLOQUEADA) {
			throw new RegraDeNegocioException("Esta conta não está bloqueada.");
		}
		status = StatusConta.ATIVA;
	}

	/**
	 * Tira o valor de um estorno. Diferente de debitar, vale também com a conta bloqueada: o caso típico é
	 * bloquear quem aplicou um golpe e devolver o dinheiro a quem caiu nele.
	 */
	public void debitarNoEstorno(BigDecimal valor) {
		if (status == StatusConta.ENCERRADA) {
			throw new RegraDeNegocioException("A conta que recebeu foi encerrada: não há de onde tirar o valor.");
		}
		if (saldo.compareTo(valor) < 0) {
			throw new RegraDeNegocioException("A conta que recebeu não tem saldo para o estorno. Faltam %s."
					.formatted(Dinheiro.formatar(valor.subtract(saldo))));
		}
		saldo = saldo.subtract(valor);
	}

	public void creditarNoEstorno(BigDecimal valor) {
		if (status == StatusConta.ENCERRADA) {
			throw new RegraDeNegocioException("A conta que enviou foi encerrada: não há para onde devolver.");
		}
		saldo = saldo.add(valor);
	}

	public boolean estaEncerrada() {
		return status == StatusConta.ENCERRADA;
	}

}

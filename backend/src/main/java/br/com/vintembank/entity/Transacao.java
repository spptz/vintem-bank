package br.com.vintembank.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Uma operação com dinheiro: um depósito ou uma transferência.
 *
 * @Immutable: depois de gravada, o Hibernate nunca gera UPDATE para ela. Junto com a falta de setters
 * e um repositório sem métodos de alterar ou apagar, o histórico fica de fato imutável.
 */
@Entity
@Immutable
@Table(name = "transacao")
public class Transacao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private TipoTransacao tipo;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal valor;

	/** Nula em depósito. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "conta_origem_id")
	private Conta contaOrigem;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conta_destino_id", nullable = false)
	private Conta contaDestino;

	@Column(name = "data_hora", nullable = false)
	private Instant dataHora;

	@Column(name = "chave_idempotencia", nullable = false, length = 64)
	private String chaveIdempotencia;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Transacao() {
	}

	private Transacao(TipoTransacao tipo, BigDecimal valor, Conta contaOrigem, Conta contaDestino,
			Instant dataHora, String chaveIdempotencia) {
		this.tipo = tipo;
		this.valor = valor;
		this.contaOrigem = contaOrigem;
		this.contaDestino = contaDestino;
		this.dataHora = dataHora;
		this.chaveIdempotencia = chaveIdempotencia;
	}

	public static Transacao deposito(Conta destino, BigDecimal valor, Instant dataHora, String chaveIdempotencia) {
		return new Transacao(TipoTransacao.DEPOSITO, valor, null, destino, dataHora, chaveIdempotencia);
	}

	public static Transacao transferencia(Conta origem, Conta destino, BigDecimal valor, Instant dataHora,
			String chaveIdempotencia) {
		return new Transacao(TipoTransacao.TRANSFERENCIA, valor, origem, destino, dataHora, chaveIdempotencia);
	}

	/**
	 * Para a idempotência: diz se esta transação é o mesmo depósito que está sendo pedido de novo.
	 * compareTo, e não equals, porque para BigDecimal 150.0 e 150.00 não são "equals".
	 */
	public boolean ehOMesmoDeposito(Conta destino, BigDecimal valor) {
		return tipo == TipoTransacao.DEPOSITO
				&& Objects.equals(contaDestino.getId(), destino.getId())
				&& this.valor.compareTo(valor) == 0;
	}

	/** Para a idempotência: mesma origem, mesmo destino e mesmo valor. */
	public boolean ehAMesmaTransferencia(Conta origem, Conta destino, BigDecimal valor) {
		return tipo == TipoTransacao.TRANSFERENCIA
				&& Objects.equals(contaOrigem.getId(), origem.getId())
				&& Objects.equals(contaDestino.getId(), destino.getId())
				&& this.valor.compareTo(valor) == 0;
	}

	public Long getId() {
		return id;
	}

	public TipoTransacao getTipo() {
		return tipo;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public Conta getContaOrigem() {
		return contaOrigem;
	}

	public Conta getContaDestino() {
		return contaDestino;
	}

	public Instant getDataHora() {
		return dataHora;
	}

	public String getChaveIdempotencia() {
		return chaveIdempotencia;
	}

}

package br.com.vintembank.entity;

import java.math.BigDecimal;
import java.time.Instant;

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
 * Uma linha do extrato: o efeito de uma transação numa conta (crédito ou débito).
 * Guarda o saldo logo depois do lançamento, para o extrato não precisar recalcular nada.
 * Imutável, pelo mesmo motivo da Transacao.
 */
@Entity
@Immutable
@Table(name = "lancamento")
public class Lancamento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "transacao_id", nullable = false)
	private Transacao transacao;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conta_id", nullable = false)
	private Conta conta;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private TipoLancamento tipo;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal valor;

	@Column(name = "saldo_apos", nullable = false, precision = 19, scale = 2)
	private BigDecimal saldoApos;

	@Column(name = "data_hora", nullable = false)
	private Instant dataHora;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Lancamento() {
	}

	private Lancamento(Transacao transacao, Conta conta, TipoLancamento tipo, BigDecimal valor) {
		this.transacao = transacao;
		this.conta = conta;
		this.tipo = tipo;
		this.valor = valor;
		this.saldoApos = conta.getSaldo();
		this.dataHora = transacao.getDataHora();
	}

	/** Registra um crédito. Chame depois de creditar a conta: o saldo atual dela vira o "saldo após". */
	public static Lancamento credito(Transacao transacao, Conta conta, BigDecimal valor) {
		return new Lancamento(transacao, conta, TipoLancamento.CREDITO, valor);
	}

	/** Registra um débito. Chame depois de debitar a conta: o saldo atual dela vira o "saldo após". */
	public static Lancamento debito(Transacao transacao, Conta conta, BigDecimal valor) {
		return new Lancamento(transacao, conta, TipoLancamento.DEBITO, valor);
	}

	public Long getId() {
		return id;
	}

	public Transacao getTransacao() {
		return transacao;
	}

	public Conta getConta() {
		return conta;
	}

	public TipoLancamento getTipo() {
		return tipo;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public BigDecimal getSaldoApos() {
		return saldoApos;
	}

	public Instant getDataHora() {
		return dataHora;
	}

}

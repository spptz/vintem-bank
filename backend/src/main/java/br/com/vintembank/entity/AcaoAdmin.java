package br.com.vintembank.entity;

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
 * Uma linha do registro do que os administradores fazem. Quem pode ver o dinheiro dos outros também deixa
 * rastro: até olhar um extrato fica registrado. Como as transações, nunca é alterada nem apagada.
 */
@Entity
@Immutable
@Table(name = "acao_admin")
public class AcaoAdmin {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "admin_id", nullable = false)
	private Usuario admin;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private TipoAcaoAdmin tipo;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conta_id", nullable = false)
	private Conta conta;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "transacao_id")
	private Transacao transacao;

	@Column(length = 200)
	private String motivo;

	@Column(name = "data_hora", nullable = false)
	private Instant dataHora;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected AcaoAdmin() {
	}

	/**
	 * @param transacao null se a ação não for sobre uma transação
	 * @param motivo    obrigatório em quem muda alguma coisa; null ao só consultar
	 */
	public AcaoAdmin(Usuario admin, TipoAcaoAdmin tipo, Conta conta, Transacao transacao, String motivo,
			Instant dataHora) {
		this.admin = admin;
		this.tipo = tipo;
		this.conta = conta;
		this.transacao = transacao;
		this.motivo = motivo;
		this.dataHora = dataHora;
	}

	public Long getId() {
		return id;
	}

}

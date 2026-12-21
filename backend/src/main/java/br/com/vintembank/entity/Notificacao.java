package br.com.vintembank.entity;

import java.math.BigDecimal;
import java.time.Instant;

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
 * Um aviso para o dono da conta. Guarda o que aconteceu, e não o texto: quem escreve a frase é
 * NotificacaoResponse. Assim dá para melhorar um texto sem mexer no que já está gravado.
 */
@Entity
@Table(name = "notificacao")
public class Notificacao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conta_id", nullable = false, updatable = false)
	private Conta conta;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 30, updatable = false)
	private TipoNotificacao tipo;

	/** Só em dinheiro recebido. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "transacao_id", updatable = false)
	private Transacao transacao;

	@Column(precision = 19, scale = 2, updatable = false)
	private BigDecimal valor;

	@Column(length = 60, updatable = false)
	private String detalhe;

	/** Pode estar no futuro: até lá, ninguém vê o aviso. */
	@Column(name = "aparece_em", nullable = false, updatable = false)
	private Instant apareceEm;

	@Column(name = "lida_em")
	private Instant lidaEm;

	/** Ainda falta enviar aos aparelhos (Web Push). Todo aviso novo começa assim. */
	@Column(name = "push_pendente", nullable = false)
	private boolean pushPendente = true;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Notificacao() {
	}

	private Notificacao(Conta conta, TipoNotificacao tipo, Transacao transacao, BigDecimal valor, String detalhe,
			Instant apareceEm) {
		this.conta = conta;
		this.tipo = tipo;
		this.transacao = transacao;
		this.valor = valor;
		this.detalhe = detalhe;
		this.apareceEm = apareceEm;
	}

	/** Para quem recebeu. O nome de quem enviou e o valor vêm da própria transação. */
	public static Notificacao dinheiroRecebido(Transacao transacao) {
		return deDinheiro(transacao.getContaDestino(), TipoNotificacao.DINHEIRO_RECEBIDO, transacao);
	}

	/** Um aviso sobre uma transação (o valor e os nomes vêm dela) para uma das duas contas. */
	public static Notificacao deDinheiro(Conta conta, TipoNotificacao tipo, Transacao transacao) {
		return new Notificacao(conta, tipo, transacao, null, null, transacao.getDataHora());
	}

	/**
	 * @param valor   null se o aviso não tiver um
	 * @param detalhe null se não houver
	 */
	public static Notificacao deSeguranca(Conta conta, TipoNotificacao tipo, BigDecimal valor, String detalhe,
			Instant apareceEm) {
		return new Notificacao(conta, tipo, null, valor, detalhe, apareceEm);
	}

	public Long getId() {
		return id;
	}

	public Conta getConta() {
		return conta;
	}

	public TipoNotificacao getTipo() {
		return tipo;
	}

	public Transacao getTransacao() {
		return transacao;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public String getDetalhe() {
		return detalhe;
	}

	public Instant getApareceEm() {
		return apareceEm;
	}

	public Instant getLidaEm() {
		return lidaEm;
	}

}

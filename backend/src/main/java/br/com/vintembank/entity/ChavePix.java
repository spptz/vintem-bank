package br.com.vintembank.entity;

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

/** Um apelido para uma conta. Não muda: para trocar, a pessoa exclui e cadastra outra. */
@Entity
@Table(name = "chave_pix")
public class ChavePix {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conta_id", nullable = false, updatable = false)
	private Conta conta;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20, updatable = false)
	private TipoChavePix tipo;

	/** Já normalizado por TipoChavePix. */
	@Column(nullable = false, length = 254, updatable = false)
	private String valor;

	@Column(name = "criada_em", nullable = false, updatable = false)
	private Instant criadaEm;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected ChavePix() {
	}

	public ChavePix(Conta conta, TipoChavePix tipo, String valor, Instant criadaEm) {
		this.conta = conta;
		this.tipo = tipo;
		this.valor = valor;
		this.criadaEm = criadaEm;
	}

	public Long getId() {
		return id;
	}

	public Conta getConta() {
		return conta;
	}

	public TipoChavePix getTipo() {
		return tipo;
	}

	public String getValor() {
		return valor;
	}

	public Instant getCriadaEm() {
		return criadaEm;
	}

}

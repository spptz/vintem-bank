package br.com.vintembank.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Uma conta que alguém salvou para transferir mais rápido. A pessoa salva não é avisada. */
@Entity
@Table(name = "contato")
public class Contato {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** De quem é a lista. */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conta_id", nullable = false, updatable = false)
	private Conta conta;

	/** Quem foi salvo. */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conta_contato_id", nullable = false, updatable = false)
	private Conta contaContato;

	/** Nulo quando a pessoa não deu apelido: aparece o nome do titular. */
	@Column(length = 40)
	private String apelido;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Contato() {
	}

	public Contato(Conta conta, Conta contaContato, String apelido, Instant criadoEm) {
		this.conta = conta;
		this.contaContato = contaContato;
		this.apelido = apelido;
		this.criadoEm = criadoEm;
	}

	public Long getId() {
		return id;
	}

	public Conta getConta() {
		return conta;
	}

	public Conta getContaContato() {
		return contaContato;
	}

	public String getApelido() {
		return apelido;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

	public void renomear(String novoApelido) {
		this.apelido = novoApelido;
	}

}

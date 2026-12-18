package br.com.vintembank.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String nome;

	/** Somente os 11 dígitos. */
	@Column(nullable = false, columnDefinition = "char(11)")
	private String cpf;

	/** Sempre em minúsculas. */
	@Column(nullable = false, length = 254)
	private String email;

	@Column(name = "senha_hash", nullable = false, length = 100)
	private String senhaHash;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Usuario() {
	}

	public Usuario(String nome, String cpf, String email, String senhaHash) {
		this.nome = nome;
		this.cpf = cpf;
		this.email = email;
		this.senhaHash = senhaHash;
		this.criadoEm = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public String getCpf() {
		return cpf;
	}

	public String getEmail() {
		return email;
	}

	public String getSenhaHash() {
		return senhaHash;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

}

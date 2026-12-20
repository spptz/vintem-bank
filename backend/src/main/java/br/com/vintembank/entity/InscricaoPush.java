package br.com.vintembank.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Um aparelho que pediu para receber os avisos. Só é lida aqui: quem grava é InscricaoPushRepository.salvar. */
@Entity
@Table(name = "inscricao_push")
public class InscricaoPush {

	@Id
	private Long id;

	@Column(name = "conta_id", nullable = false)
	private Long contaId;

	@Column(nullable = false, length = 1000)
	private String endpoint;

	@Column(nullable = false, length = 100)
	private String p256dh;

	@Column(nullable = false, length = 50)
	private String auth;

	@Column(name = "criada_em", nullable = false)
	private Instant criadaEm;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected InscricaoPush() {
	}

	public Long getId() {
		return id;
	}

	public Long getContaId() {
		return contaId;
	}

	public String getEndpoint() {
		return endpoint;
	}

	public String getP256dh() {
		return p256dh;
	}

	public String getAuth() {
		return auth;
	}

	public Instant getCriadaEm() {
		return criadaEm;
	}

	// O endereço dá acesso ao aparelho: não vai para log nenhum.
	@Override
	public String toString() {
		return "InscricaoPush[id=" + id + "]";
	}

}

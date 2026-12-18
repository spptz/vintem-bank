package br.com.vintembank.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Um refresh token emitido. Guardamos só o hash dele; o valor de verdade fica apenas no cookie do navegador.
 * Todos os tokens de um mesmo login compartilham a mesma "família" (uma sessão).
 */
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "usuario_id", nullable = false, updatable = false)
	private Long usuarioId;

	@Column(nullable = false, updatable = false, columnDefinition = "char(36)")
	private String familia;

	@Column(name = "hash_token", nullable = false, updatable = false, columnDefinition = "char(64)")
	private String hashToken;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	@Column(name = "expira_em", nullable = false, updatable = false)
	private Instant expiraEm;

	@Column(name = "sessao_expira_em", nullable = false, updatable = false)
	private Instant sessaoExpiraEm;

	@Column(name = "usado_em")
	private Instant usadoEm;

	@Column(name = "revogado_em")
	private Instant revogadoEm;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected RefreshToken() {
	}

	public RefreshToken(Long usuarioId, String familia, String hashToken, Instant criadoEm, Instant expiraEm,
			Instant sessaoExpiraEm) {
		this.usuarioId = usuarioId;
		this.familia = familia;
		this.hashToken = hashToken;
		this.criadoEm = criadoEm;
		this.expiraEm = expiraEm;
		this.sessaoExpiraEm = sessaoExpiraEm;
	}

	public boolean foiUsado() {
		return usadoEm != null;
	}

	public boolean foiRevogado() {
		return revogadoEm != null;
	}

	/** Expirou por inatividade ou porque a sessão chegou ao tempo máximo. */
	public boolean expirou(Instant agora) {
		return !agora.isBefore(expiraEm) || !agora.isBefore(sessaoExpiraEm);
	}

	public void marcarComoUsado(Instant agora) {
		this.usadoEm = agora;
	}

	public Long getId() {
		return id;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public String getFamilia() {
		return familia;
	}

	public Instant getSessaoExpiraEm() {
		return sessaoExpiraEm;
	}

	public Instant getUsadoEm() {
		return usadoEm;
	}

}

package br.com.vintembank.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** O JPEG da foto de perfil. Como no Endereco, o id é o do usuário: no máximo uma foto por pessoa. */
@Entity
@Table(name = "foto_perfil")
public class FotoPerfil {

	@Id
	@Column(name = "usuario_id")
	private Long usuarioId;

	@Column(nullable = false, columnDefinition = "mediumblob")
	private byte[] conteudo;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected FotoPerfil() {
	}

	public FotoPerfil(Long usuarioId, byte[] conteudo) {
		this.usuarioId = usuarioId;
		this.conteudo = conteudo;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public byte[] getConteudo() {
		return conteudo;
	}

}

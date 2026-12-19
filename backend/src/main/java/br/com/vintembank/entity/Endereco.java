package br.com.vintembank.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * O endereço de um usuário. O id é o próprio id do usuário, então cada pessoa tem no máximo um.
 *
 * Não tem setters: alterar o endereço é trocar por outro inteiro (o PUT da API), e salvar um Endereco
 * com um id que já existe faz o Hibernate atualizar a linha em vez de criar outra.
 */
@Entity
@Table(name = "endereco")
public class Endereco {

	@Id
	@Column(name = "usuario_id")
	private Long usuarioId;

	/** Somente os 8 dígitos. */
	@Column(nullable = false, columnDefinition = "char(8)")
	private String cep;

	@Column(nullable = false, length = 150)
	private String logradouro;

	@Column(nullable = false, length = 10)
	private String numero;

	/** Opcional. */
	@Column(length = 60)
	private String complemento;

	@Column(nullable = false, length = 80)
	private String bairro;

	@Column(nullable = false, length = 80)
	private String cidade;

	@Column(nullable = false, columnDefinition = "char(2)")
	private String uf;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Endereco() {
	}

	public Endereco(Long usuarioId, String cep, String logradouro, String numero, String complemento, String bairro,
			String cidade, String uf) {
		this.usuarioId = usuarioId;
		this.cep = cep;
		this.logradouro = logradouro;
		this.numero = numero;
		this.complemento = complemento;
		this.bairro = bairro;
		this.cidade = cidade;
		this.uf = uf;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public String getCep() {
		return cep;
	}

	public String getLogradouro() {
		return logradouro;
	}

	public String getNumero() {
		return numero;
	}

	public String getComplemento() {
		return complemento;
	}

	public String getBairro() {
		return bairro;
	}

	public String getCidade() {
		return cidade;
	}

	public String getUf() {
		return uf;
	}

}

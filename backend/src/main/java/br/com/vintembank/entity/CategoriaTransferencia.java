package br.com.vintembank.entity;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A categoria que quem enviou deu a uma transferência. É uma anotação particular, fora da transação:
 * pode mudar quando a pessoa quiser, e quem recebeu não a vê.
 *
 * @Immutable aqui só diz ao Hibernate para não gerar UPDATE: quem grava é CategoriaRepository.definir.
 */
@Entity
@Immutable
@Table(name = "categoria_transferencia")
public class CategoriaTransferencia {

	@Id
	@Column(name = "transacao_id")
	private Long transacaoId;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private Categoria categoria;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected CategoriaTransferencia() {
	}

	public Long getTransacaoId() {
		return transacaoId;
	}

	public Categoria getCategoria() {
		return categoria;
	}

}

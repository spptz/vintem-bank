package br.com.vintembank.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import br.com.vintembank.exception.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "conta")
public class Conta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false, updatable = false)
	private Usuario usuario;

	/** Formato 000000-0: seis dígitos e um dígito verificador. */
	@Column(nullable = false, length = 20, updatable = false)
	private String numero;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal saldo;

	// No MySQL, o Hibernate esperaria uma coluna do tipo ENUM. A nossa é VARCHAR, então avisamos.
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private StatusConta status;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Conta() {
	}

	public Conta(Usuario usuario, String numero) {
		this.usuario = usuario;
		this.numero = numero;
		this.saldo = new BigDecimal("0.00");
		this.status = StatusConta.ATIVA;
	}

	public Long getId() {
		return id;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public String getNumero() {
		return numero;
	}

	public BigDecimal getSaldo() {
		return saldo;
	}

	public StatusConta getStatus() {
		return status;
	}

	// ---------- regras de movimentação ----------

	/** Soma um valor ao saldo. Só funciona com a conta ATIVA. */
	public void creditar(BigDecimal valor) {
		garantirQuePodeMovimentar();
		if (valor == null || valor.signum() <= 0) {
			throw new IllegalArgumentException("O valor do crédito precisa ser positivo.");
		}
		saldo = saldo.add(valor);
	}

	/** Conta BLOQUEADA ainda pode ser consultada, mas não movimenta dinheiro. ENCERRADA, nada. */
	public void garantirQuePodeMovimentar() {
		switch (status) {
		case ATIVA -> {
			// tudo certo
		}
		case BLOQUEADA -> throw new RegraDeNegocioException(
				"Sua conta está bloqueada. Depósitos e transferências estão suspensos.");
		case ENCERRADA -> throw new RegraDeNegocioException("Esta conta foi encerrada.");
		}
	}

	public boolean estaEncerrada() {
		return status == StatusConta.ENCERRADA;
	}

}

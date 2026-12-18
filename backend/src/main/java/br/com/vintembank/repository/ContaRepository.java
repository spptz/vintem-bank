package br.com.vintembank.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Conta;
import jakarta.persistence.LockModeType;

public interface ContaRepository extends JpaRepository<Conta, Long> {

	Optional<Conta> findByUsuarioId(Long usuarioId);

	boolean existsByNumero(String numero);

	/**
	 * Busca a conta do usuário e trava a linha até o fim da transação (SELECT ... FOR UPDATE).
	 * Toda operação que mexe no saldo começa por aqui: duas operações na mesma conta
	 * passam uma de cada vez, e nenhuma soma se perde.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Conta c where c.usuario.id = :usuarioId")
	Optional<Conta> travarPorUsuarioId(@Param("usuarioId") Long usuarioId);

}

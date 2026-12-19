package br.com.vintembank.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.RefreshToken;
import jakarta.persistence.LockModeType;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByHashToken(String hashToken);

	/** Só o dono do token, sem travar: a renovação precisa travar o usuário antes do token. */
	@Query("select r.usuarioId from RefreshToken r where r.hashToken = :hash")
	Optional<Long> usuarioIdPorHash(@Param("hash") String hash);

	/**
	 * Busca e trava o token (SELECT ... FOR UPDATE). Duas renovações com o mesmo token
	 * (duas abas, por exemplo) passam uma de cada vez: a segunda já vê o token como usado.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from RefreshToken r where r.hashToken = :hash")
	Optional<RefreshToken> travarPorHash(@Param("hash") String hash);

	/**
	 * Revoga todos os tokens de uma sessão: logout, ou suspeita de roubo.
	 *
	 * Este UPDATE vai direto ao banco, sem passar pelas entidades que o Hibernate tem em memória.
	 * flushAutomatically grava antes o que estiver pendente; clearAutomatically descarta as cópias
	 * em memória depois, para ninguém continuar lendo um token "não revogado" que já foi revogado.
	 */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update RefreshToken r set r.revogadoEm = :agora where r.familia = :familia and r.revogadoEm is null")
	int revogarFamilia(@Param("familia") String familia, @Param("agora") Instant agora);

	/** Revoga todas as sessões do usuário, menos uma. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update RefreshToken r set r.revogadoEm = :agora
			where r.usuarioId = :usuarioId and r.familia <> :familia and r.revogadoEm is null""")
	int revogarOutrasFamilias(@Param("usuarioId") Long usuarioId, @Param("familia") String familia,
			@Param("agora") Instant agora);

	/** Revoga todas as sessões do usuário. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update RefreshToken r set r.revogadoEm = :agora where r.usuarioId = :usuarioId and r.revogadoEm is null")
	int revogarTodas(@Param("usuarioId") Long usuarioId, @Param("agora") Instant agora);

}

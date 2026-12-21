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

	/** Trava uma conta pelo id. Na transferência, as duas contas são travadas em ordem crescente de id. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Conta c where c.id = :id")
	Optional<Conta> travarPorId(@Param("id") Long id);

	/** Só o id, sem travar: usado para descobrir em que ordem travar as contas. */
	@Query("select c.id from Conta c where c.usuario.id = :usuarioId")
	Optional<Long> idPorUsuario(@Param("usuarioId") Long usuarioId);

	@Query("select c.id from Conta c where c.numero = :numero")
	Optional<Long> idPorNumero(@Param("numero") String numero);

	/**
	 * A busca do painel de administração: por parte do nome, pelo e-mail, pelo CPF ou pelo número da conta.
	 * Os parâmetros que não se aplicam vêm nulos, e "x = null" nunca é verdadeiro em SQL.
	 */
	@Query(value = """
			select new br.com.vintembank.dto.AdminContaResponse(
				c.numero, u.nome, u.email, u.cpf, c.status, c.saldo, u.criadoEm, u.papel)
			from Conta c join c.usuario u
			where lower(u.nome) like :nome escape '!' or u.email = :email or u.cpf = :cpf or c.numero = :numero
			order by u.nome, c.id""",
			countQuery = """
			select count(c) from Conta c join c.usuario u
			where lower(u.nome) like :nome escape '!' or u.email = :email or u.cpf = :cpf or c.numero = :numero""")
	org.springframework.data.domain.Page<br.com.vintembank.dto.AdminContaResponse> buscarParaAdmin(
			@Param("nome") String nome, @Param("email") String email, @Param("cpf") String cpf,
			@Param("numero") String numero, org.springframework.data.domain.Pageable pagina);

	/** A conta com o titular já carregado ("join fetch"): uma consulta só, em vez de duas. */
	@Query("select c from Conta c join fetch c.usuario where c.numero = :numero")
	Optional<Conta> buscarComTitular(@Param("numero") String numero);

}

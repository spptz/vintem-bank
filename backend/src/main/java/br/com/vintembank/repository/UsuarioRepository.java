package br.com.vintembank.repository;

import java.util.Optional;
import java.util.function.Function;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Usuario;
import br.com.vintembank.util.Normalizacao;
import jakarta.persistence.LockModeType;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	/** Para a área de administração: lido a cada pedido, então tirar o papel vale na hora. */
	@Query("select (count(u) > 0) from Usuario u where u.id = :id and u.papel = br.com.vintembank.entity.Papel.ADMIN")
	boolean ehAdmin(@Param("id") Long id);

	Optional<Usuario> findByEmail(String email);

	Optional<Usuario> findByCpf(String cpf);

	boolean existsByEmail(String email);

	/** O e-mail é de outra pessoa? (Salvar de novo o próprio e-mail não é conflito.) */
	boolean existsByEmailAndIdNot(String email, Long id);

	boolean existsByCpf(String cpf);

	// PESSIMISTIC_WRITE vira "SELECT ... FOR UPDATE": a linha fica travada até o fim da transação.
	// Outra transação que tentar travar a mesma linha espera a primeira terminar.

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Usuario u where u.email = :email")
	Optional<Usuario> travarPorEmail(@Param("email") String email);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Usuario u where u.cpf = :cpf")
	Optional<Usuario> travarPorCpf(@Param("cpf") String cpf);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Usuario u where u.id = :id")
	Optional<Usuario> travarPorId(@Param("id") Long id);

	/** Busca pelo que a pessoa digitou no login: e-mail (tem "@") ou CPF, com ou sem pontuação. */
	default Optional<Usuario> buscarPorIdentificador(String identificador) {
		return porIdentificador(identificador, this::findByEmail, this::findByCpf);
	}

	/** Igual a buscarPorIdentificador, mas trava a linha do usuário até o fim da transação. */
	default Optional<Usuario> travarPorIdentificador(String identificador) {
		return porIdentificador(identificador, this::travarPorEmail, this::travarPorCpf);
	}

	private Optional<Usuario> porIdentificador(String identificador,
			Function<String, Optional<Usuario>> porEmail, Function<String, Optional<Usuario>> porCpf) {
		if (identificador == null || identificador.isBlank()) {
			return Optional.empty();
		}
		if (identificador.contains("@")) {
			return porEmail.apply(Normalizacao.email(identificador));
		}
		String cpf = Normalizacao.somenteDigitos(identificador);
		return cpf.length() == 11 ? porCpf.apply(cpf) : Optional.empty();
	}

}

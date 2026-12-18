package br.com.vintembank.service;

import java.util.Optional;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.entity.Usuario;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Diz ao Spring Security como achar um usuário no login. O identificador pode ser e-mail ou CPF:
 * se tem "@", é e-mail; se não, tiramos a pontuação e tratamos como CPF.
 * O "username" devolvido é o id do usuário, que depois vai para dentro do token.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarios;

	public UsuarioDetailsService(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String identificador) {
		Usuario usuario = buscar(identificador)
				.orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));

		return User.withUsername(usuario.getId().toString())
				.password(usuario.getSenhaHash())
				.build();
	}

	private Optional<Usuario> buscar(String identificador) {
		if (identificador == null || identificador.isBlank()) {
			return Optional.empty();
		}
		if (identificador.contains("@")) {
			return usuarios.findByEmail(Normalizacao.email(identificador));
		}
		String cpf = Normalizacao.somenteDigitos(identificador);
		return cpf.length() == 11 ? usuarios.findByCpf(cpf) : Optional.empty();
	}

}

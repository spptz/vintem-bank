package br.com.vintembank.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.com.vintembank.entity.Usuario;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Diz ao Spring Security como achar um usuário no login. O identificador pode ser e-mail ou CPF
 * (veja UsuarioRepository.buscarPorIdentificador).
 * O "username" devolvido é o id do usuário, que depois vai para dentro do token.
 *
 * Sem @Transactional, de propósito. Este método roda dentro da transação do login; com a anotação,
 * lançar UsernameNotFoundException aqui condenaria a transação inteira, e o login com e-mail inexistente
 * daria erro 500 em vez do 401 da senha errada, revelando quem tem cadastro.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarios;

	public UsuarioDetailsService(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	@Override
	public UserDetails loadUserByUsername(String identificador) {
		Usuario usuario = usuarios.buscarPorIdentificador(identificador)
				.orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));

		return User.withUsername(usuario.getId().toString())
				.password(usuario.getSenhaHash())
				.build();
	}

}

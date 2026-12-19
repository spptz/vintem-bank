package br.com.vintembank.service;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.com.vintembank.config.LoginProperties;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.LoginBloqueadoException;
import br.com.vintembank.exception.SenhaIncorretaException;

/**
 * O limite de senhas erradas, compartilhado entre o login e as operações que pedem a senha de novo.
 * O contador é o mesmo: senão, quem pegasse um celular desbloqueado testaria senhas sem limite
 * na tela de trocar a senha.
 *
 * Quem chama precisa ter travado a linha do usuário, e a transação não pode ser desfeita pela exceção
 * (noRollbackFor), ou o contador se perde.
 */
@Component
public class TentativasDeSenha {

	private static final Logger log = LoggerFactory.getLogger(TentativasDeSenha.class);

	private final LoginProperties regras;
	private final PasswordEncoder passwordEncoder;

	public TentativasDeSenha(LoginProperties regras, PasswordEncoder passwordEncoder) {
		this.regras = regras;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Confere a senha de quem já está logado, antes de uma operação sensível.
	 *
	 * @param campo o campo do formulário em que a senha foi digitada, para o front mostrar o erro nele
	 */
	public void conferirSenha(Usuario usuario, String senha, String campo) {
		garantirQuePodeTentar(usuario);
		if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
			registrarFalha(usuario);
			throw new SenhaIncorretaException(campo);
		}
		usuario.registrarLoginComSucesso();
	}

	/** Durante o bloqueio, recusa sem nem conferir a senha. */
	public void garantirQuePodeTentar(Usuario usuario) {
		Instant agora = Instant.now();
		if (usuario.loginBloqueado(agora)) {
			throw new LoginBloqueadoException(Duration.between(agora, usuario.getBloqueadoAte()));
		}
	}

	/** Soma 1 no contador. Ao atingir o limite, bloqueia e lança LoginBloqueadoException. */
	public void registrarFalha(Usuario usuario) {
		boolean bloqueou = usuario.registrarFalhaDeLogin(Instant.now(), regras.tentativasMaximas(),
				regras.tempoDeBloqueio());
		if (bloqueou) {
			log.warn("Login do usuário {} bloqueado por {} após {} senhas erradas", usuario.getId(),
					regras.tempoDeBloqueio(), regras.tentativasMaximas());
			throw new LoginBloqueadoException(regras.tempoDeBloqueio());
		}
	}

}

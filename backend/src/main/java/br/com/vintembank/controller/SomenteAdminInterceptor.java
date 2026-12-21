package br.com.vintembank.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * A porta da área /admin. Confere no banco, a cada pedido, se quem chama é administrador: o papel não vai no
 * token, então tirar o papel de alguém vale na hora, e não só quando o token vencer.
 *
 * Quem não é administrador recebe 404, como se a área nem existisse: não há por que contar que ela existe.
 */
@Component
public class SomenteAdminInterceptor implements HandlerInterceptor {

	private final UsuarioRepository usuarios;

	public SomenteAdminInterceptor(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		Authentication quem = SecurityContextHolder.getContext().getAuthentication();
		if (quem == null || !usuarios.ehAdmin(Long.valueOf(quem.getName()))) {
			throw new RecursoNaoEncontradoException("Não encontrado.");
		}
		return true;
	}

}

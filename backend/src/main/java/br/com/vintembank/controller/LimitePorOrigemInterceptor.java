package br.com.vintembank.controller;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import br.com.vintembank.service.LimitePorOrigem;
import br.com.vintembank.service.LimitePorOrigem.Vaga;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Aplica o LimitePorOrigem no login e no cadastro. Um interceptor roda em volta do controller:
 * preHandle antes dele, e afterCompletion quando a resposta já está decidida.
 *
 * De onde vem o endereço: em produção, quem fala com a API é o Caddy, que informa o endereço real da pessoa
 * no cabeçalho X-Forwarded-For. O Caddy descarta o que a própria pessoa mandar nesse cabeçalho, então
 * não adianta inventar um endereço a cada tentativa.
 */
@Component
public class LimitePorOrigemInterceptor implements HandlerInterceptor {

	private static final String VAGA = LimitePorOrigemInterceptor.class.getName() + ".vaga";

	private final LimitePorOrigem limite;

	public LimitePorOrigemInterceptor(LimitePorOrigem limite) {
		this.limite = limite;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		// A rota que o Spring escolheu, e não o texto da URL: "/auth/%63adastro" é a mesma rota escrita de outro jeito.
		boolean cadastro = "/auth/cadastro".equals(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
		request.setAttribute(VAGA, limite.ocupar(request.getRemoteAddr(), cadastro));
		return true;
	}

	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
			Exception erro) {
		if (request.getAttribute(VAGA) instanceof Vaga vaga) {
			limite.concluir(vaga, erro == null && response.getStatus() < 300);
		}
	}

}

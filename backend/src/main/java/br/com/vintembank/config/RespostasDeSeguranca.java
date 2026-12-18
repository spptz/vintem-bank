package br.com.vintembank.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Os erros de token (ausente, inválido ou expirado) acontecem num filtro, antes de chegar a qualquer controller,
 * então o @RestControllerAdvice não os veria. Esta classe repassa esses erros para o mesmo mecanismo
 * dos controllers. Assim, todas as respostas de erro saem do TratadorDeErros, no mesmo formato.
 */
@Component
public class RespostasDeSeguranca implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final HandlerExceptionResolver resolver;

	public RespostasDeSeguranca(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
		this.resolver = resolver;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException excecao) {
		resolver.resolveException(request, response, null, excecao);
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException excecao) {
		resolver.resolveException(request, response, null, excecao);
	}

}

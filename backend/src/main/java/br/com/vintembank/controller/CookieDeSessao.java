package br.com.vintembank.controller;

import java.time.Duration;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import br.com.vintembank.config.SessaoProperties;

/**
 * Monta o cookie do refresh token.
 *
 * - HttpOnly: o JavaScript da página não consegue ler o cookie. Um script malicioso (XSS) não rouba o token.
 * - Secure: só viaja por HTTPS (os navegadores abrem exceção para http://localhost).
 * - SameSite=Strict: o navegador não envia o cookie em requisições que partem de outro site (proteção contra CSRF).
 * - Path=/api/auth: o cookie só vai para as rotas de sessão, e não para toda a API.
 * - Max-Age: o navegador apaga o cookie sozinho quando o token vence.
 */
@Component
public class CookieDeSessao {

	public static final String NOME = "vintem_refresh";

	private final SessaoProperties regras;

	public CookieDeSessao(SessaoProperties regras) {
		this.regras = regras;
	}

	public String criar(String valor, Duration validade) {
		return base(valor).maxAge(validade).build().toString();
	}

	/** Um cookie com o mesmo nome e Max-Age=0 faz o navegador apagar o que tinha. */
	public String apagar() {
		return base("").maxAge(Duration.ZERO).build().toString();
	}

	private ResponseCookie.ResponseCookieBuilder base(String valor) {
		return ResponseCookie.from(NOME, valor)
				.httpOnly(true)
				.secure(regras.cookieSeguro())
				.sameSite("Strict")
				.path(regras.cookieCaminho());
	}

}

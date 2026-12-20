package br.com.vintembank.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.AuthResponse;
import br.com.vintembank.dto.CadastroRequest;
import br.com.vintembank.dto.LoginRequest;
import br.com.vintembank.exception.SessaoInvalidaException;
import br.com.vintembank.service.AuthService;
import br.com.vintembank.service.Autenticacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Cadastro, login e sessão")
@SecurityRequirements // rotas públicas: não pedem token no Swagger
public class AuthController {

	private final AuthService authService;
	private final CookieDeSessao cookieDeSessao;

	public AuthController(AuthService authService, CookieDeSessao cookieDeSessao) {
		this.authService = authService;
		this.cookieDeSessao = cookieDeSessao;
	}

	@PostMapping("/cadastro")
	@Operation(summary = "Cria o usuário e a conta, e já devolve o token (e o cookie de sessão)")
	public ResponseEntity<AuthResponse> cadastrar(@Valid @RequestBody CadastroRequest pedido) {
		return comCookie(ResponseEntity.status(HttpStatus.CREATED), authService.cadastrar(pedido));
	}

	@PostMapping("/login")
	@Operation(summary = "Entra com e-mail ou CPF e senha; devolve o token e o cookie de sessão")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest pedido,
			@Parameter(hidden = true) @RequestHeader(name = HttpHeaders.USER_AGENT, required = false) String userAgent) {
		return comCookie(ResponseEntity.ok(), authService.login(pedido, userAgent));
	}

	@PostMapping("/refresh")
	@Operation(
			summary = "Renova o token de acesso usando o cookie de sessão",
			description = "O refresh token vem do cookie HttpOnly e é trocado por um novo a cada chamada. "
					+ "401 se a sessão terminou; 409 se outra aba renovou no mesmo instante (basta tentar de novo).")
	public ResponseEntity<AuthResponse> renovar(
			@Parameter(hidden = true) @CookieValue(name = CookieDeSessao.NOME, required = false) String refreshToken) {
		if (refreshToken == null || refreshToken.isBlank()) {
			throw new SessaoInvalidaException();
		}
		return comCookie(ResponseEntity.ok(), authService.renovar(refreshToken));
	}

	@PostMapping("/logout")
	@Operation(summary = "Encerra a sessão no servidor e apaga o cookie")
	public ResponseEntity<Void> sair(
			@Parameter(hidden = true) @CookieValue(name = CookieDeSessao.NOME, required = false) String refreshToken) {
		if (refreshToken != null && !refreshToken.isBlank()) {
			authService.sair(refreshToken);
		}
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookieDeSessao.apagar()).build();
	}

	/** O token de acesso vai no corpo; o refresh token, só no cookie. */
	private ResponseEntity<AuthResponse> comCookie(ResponseEntity.BodyBuilder resposta, Autenticacao autenticacao) {
		String cookie = cookieDeSessao.criar(autenticacao.refreshToken().valor(), autenticacao.refreshToken().validade());
		return resposta.header(HttpHeaders.SET_COOKIE, cookie).body(autenticacao.resposta());
	}

}

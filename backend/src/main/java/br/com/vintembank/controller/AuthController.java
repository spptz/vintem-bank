package br.com.vintembank.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.AuthResponse;
import br.com.vintembank.dto.CadastroRequest;
import br.com.vintembank.dto.LoginRequest;
import br.com.vintembank.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Cadastro e login")
@SecurityRequirements // rotas públicas: não pedem token no Swagger
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/cadastro")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Cria o usuário e a conta, e já devolve o token")
	public AuthResponse cadastrar(@Valid @RequestBody CadastroRequest pedido) {
		return authService.cadastrar(pedido);
	}

	@PostMapping("/login")
	@Operation(summary = "Entra com e-mail ou CPF e senha")
	public AuthResponse login(@Valid @RequestBody LoginRequest pedido) {
		return authService.login(pedido);
	}

}

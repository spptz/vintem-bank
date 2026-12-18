package br.com.vintembank.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.ContaResponse;
import br.com.vintembank.service.ContaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/conta")
@Tag(name = "Conta")
public class ContaController {

	private final ContaService contaService;

	public ContaController(ContaService contaService) {
		this.contaService = contaService;
	}

	@GetMapping
	@Operation(summary = "Número, saldo e status da conta do usuário logado")
	public ContaResponse consultar(@UsuarioLogado Long usuarioId) {
		return contaService.consultar(usuarioId);
	}

}

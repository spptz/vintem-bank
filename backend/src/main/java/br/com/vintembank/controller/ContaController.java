package br.com.vintembank.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.ContaResponse;
import br.com.vintembank.dto.TitularResponse;
import br.com.vintembank.service.ContaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Conta")
public class ContaController {

	private final ContaService contaService;

	public ContaController(ContaService contaService) {
		this.contaService = contaService;
	}

	@GetMapping("/conta")
	@Operation(summary = "Agência, número, saldo e status da conta do usuário logado")
	public ContaResponse consultar(@UsuarioLogado Long usuarioId) {
		return contaService.consultar(usuarioId);
	}

	@GetMapping("/contas/{numero}")
	@Operation(
			summary = "Mostra quem vai receber, antes de confirmar uma transferência",
			description = "Devolve nome, CPF mascarado, instituição, agência e conta, como a tela de confirmação do Pix. "
					+ "404 se a conta não existe; 422 se for a sua própria conta ou se ela não puder receber.")
	public TitularResponse buscarDestinatario(
			@UsuarioLogado Long usuarioId,
			@Parameter(description = "Número da conta, no formato 000000-0", example = "482913-1")
			@PathVariable String numero) {
		return contaService.buscarDestinatario(usuarioId, numero.strip());
	}

}

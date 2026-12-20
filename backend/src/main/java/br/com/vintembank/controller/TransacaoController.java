package br.com.vintembank.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.CategoriaRequest;
import br.com.vintembank.dto.Comprovante;
import br.com.vintembank.service.TransacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Extrato")
public class TransacaoController {

	private final TransacaoService transacaoService;

	public TransacaoController(TransacaoService transacaoService) {
		this.transacaoService = transacaoService;
	}

	@GetMapping("/transacoes/{id}")
	@Operation(
			summary = "Reabre o comprovante de uma transação",
			description = "Só para transações em que o usuário é a origem ou o destino; as outras dão 404. "
					+ "O campo \"tipo\" diz o formato: DEPOSITO ou TRANSFERENCIA.")
	public Comprovante comprovante(
			@UsuarioLogado Long usuarioId,
			@Parameter(description = "O transacaoId que aparece no extrato", example = "2")
			@PathVariable Long id) {
		return transacaoService.comprovante(usuarioId, id);
	}

	@PutMapping("/transacoes/{id}/categoria")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(
			summary = "Escolhe ou troca a categoria de uma transferência enviada",
			description = "Só quem enviou vê a categoria. 422 em depósitos e no que foi recebido.")
	public void categorizar(@UsuarioLogado Long usuarioId, @PathVariable Long id,
			@Valid @RequestBody CategoriaRequest pedido) {
		transacaoService.categorizar(usuarioId, id, pedido.categoria());
	}

}

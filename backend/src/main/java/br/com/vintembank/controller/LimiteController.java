package br.com.vintembank.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.AlterarLimiteRequest;
import br.com.vintembank.dto.LimitesResponse;
import br.com.vintembank.service.LimiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/limites")
@Tag(name = "Limites", description = "Quanto a conta pode transferir por período")
public class LimiteController {

	private final LimiteService limiteService;

	public LimiteController(LimiteService limiteService) {
		this.limiteService = limiteService;
	}

	@GetMapping
	@Operation(summary = "O limite da conta, quanto já foi usado e quanto resta agora")
	public LimitesResponse consultar(@UsuarioLogado Long usuarioId) {
		return limiteService.consultar(usuarioId);
	}

	@PutMapping("/diario")
	@Operation(
			summary = "Altera o limite diário",
			description = "Diminuir vale na hora. Aumentar exige a senhaAtual e só vale 24 horas depois. "
					+ "Informar o limite atual cancela um aumento pendente.")
	public LimitesResponse alterar(@UsuarioLogado Long usuarioId, @Valid @RequestBody AlterarLimiteRequest pedido) {
		return limiteService.alterar(usuarioId, pedido.valor(), pedido.senhaAtual());
	}

}

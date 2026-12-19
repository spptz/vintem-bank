package br.com.vintembank.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.ContatoResponse;
import br.com.vintembank.dto.ContatosResponse;
import br.com.vintembank.dto.RenomearContatoRequest;
import br.com.vintembank.dto.SalvarContatoRequest;
import br.com.vintembank.service.ContatoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/contatos")
@Tag(name = "Contatos", description = "Contas salvas e recentes, para transferir mais rápido")
public class ContatoController {

	private final ContatoService contatoService;

	public ContatoController(ContatoService contatoService) {
		this.contatoService = contatoService;
	}

	@GetMapping
	@Operation(summary = "Os contatos salvos e os últimos para quem o usuário transferiu")
	public ContatosResponse listar(@UsuarioLogado Long usuarioId) {
		return contatoService.listar(usuarioId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Salva uma conta nos contatos (até 50)", description = "409 se ela já estiver salva.")
	public ContatoResponse salvar(@UsuarioLogado Long usuarioId, @Valid @RequestBody SalvarContatoRequest pedido) {
		return contatoService.salvar(usuarioId, pedido.conta(), pedido.apelido());
	}

	@PutMapping("/{id}")
	@Operation(summary = "Troca o apelido; vazio volta ao nome do titular")
	public ContatoResponse renomear(@UsuarioLogado Long usuarioId, @PathVariable Long id,
			@Valid @RequestBody RenomearContatoRequest pedido) {
		return contatoService.renomear(usuarioId, id, pedido.apelido());
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui um contato; 404 se ele não for seu")
	public void excluir(@UsuarioLogado Long usuarioId, @PathVariable Long id) {
		contatoService.excluir(usuarioId, id);
	}

}

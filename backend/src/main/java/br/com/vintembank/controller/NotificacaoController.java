package br.com.vintembank.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.MarcarComoLidasRequest;
import br.com.vintembank.dto.NaoLidasResponse;
import br.com.vintembank.dto.NotificacoesResponse;
import br.com.vintembank.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/notificacoes")
@Tag(name = "Notificações", description = "Dinheiro que chegou e mudanças na segurança da conta")
public class NotificacaoController {

	private final NotificacaoService notificacaoService;

	public NotificacaoController(NotificacaoService notificacaoService) {
		this.notificacaoService = notificacaoService;
	}

	@GetMapping
	@Operation(summary = "Os avisos dos últimos 90 dias, do mais recente para o mais antigo, de 20 em 20")
	public NotificacoesResponse listar(@UsuarioLogado Long usuarioId, @RequestParam(defaultValue = "1") int pagina) {
		return notificacaoService.listar(usuarioId, pagina);
	}

	@GetMapping("/nao-lidas")
	@Operation(summary = "Só a quantidade de não lidas, para o número do sininho")
	public NaoLidasResponse contarNaoLidas(@UsuarioLogado Long usuarioId) {
		return notificacaoService.contarNaoLidas(usuarioId);
	}

	@PutMapping("/lidas")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Marca como lidas todas até um certo aviso")
	public void marcarComoLidas(@UsuarioLogado Long usuarioId, @Valid @RequestBody MarcarComoLidasRequest pedido) {
		notificacaoService.marcarComoLidas(usuarioId, pedido.ate());
	}

}

package br.com.vintembank.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.CancelarPushRequest;
import br.com.vintembank.dto.ChavePushResponse;
import br.com.vintembank.dto.InscricaoPushRequest;
import br.com.vintembank.service.PushService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/push")
@Tag(name = "Notificações", description = "Dinheiro que chegou e mudanças na segurança da conta")
public class PushController {

	private final PushService pushService;

	public PushController(PushService pushService) {
		this.pushService = pushService;
	}

	@GetMapping("/chave-publica")
	@Operation(summary = "A chave para o navegador se inscrever; 404 se o push estiver desligado no servidor")
	public ChavePushResponse chavePublica() {
		return new ChavePushResponse(pushService.chavePublica());
	}

	@PostMapping("/inscricoes")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(
			summary = "Passa a enviar os avisos para este aparelho",
			description = "Mande o resultado de pushManager.subscribe(). Só endereços de serviços de push conhecidos "
					+ "(Apple, Google, Mozilla, Microsoft). Até 10 aparelhos por conta; o mais antigo sai.")
	public void inscrever(@UsuarioLogado Long usuarioId, @Valid @RequestBody InscricaoPushRequest pedido) {
		pushService.inscrever(usuarioId, pedido.endpoint(), pedido.keys().p256dh(), pedido.keys().auth());
	}

	@DeleteMapping("/inscricoes")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Para de enviar para este aparelho")
	public void cancelar(@UsuarioLogado Long usuarioId, @Valid @RequestBody CancelarPushRequest pedido) {
		pushService.cancelar(usuarioId, pedido.endpoint());
	}

}

package br.com.vintembank.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.AlterarSenhaRequest;
import br.com.vintembank.dto.EncerrarContaRequest;
import br.com.vintembank.service.SegurancaDaContaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Ficam em /auth porque o cookie de sessão só é enviado para /api/auth, e é ele que diz qual é o
 * dispositivo atual. Diferente do login, estas rotas exigem o token de acesso: quem autoriza é o token,
 * e o cookie serve só para saber qual sessão poupar.
 */
@RestController
@RequestMapping("/auth")
@Tag(name = "Segurança da conta", description = "Senha, sessões e encerramento")
public class SegurancaDaContaController {

	private final SegurancaDaContaService seguranca;
	private final CookieDeSessao cookieDeSessao;

	public SegurancaDaContaController(SegurancaDaContaService seguranca, CookieDeSessao cookieDeSessao) {
		this.seguranca = seguranca;
		this.cookieDeSessao = cookieDeSessao;
	}

	@PostMapping("/senha")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(
			summary = "Troca a senha e encerra as sessões nos outros dispositivos",
			description = "422 se a senha atual estiver errada (e conta como tentativa de login errada); "
					+ "429 depois de 5 erros. Sem o cookie de sessão, todas as sessões são encerradas.")
	public void alterarSenha(
			@UsuarioLogado Long usuarioId,
			@Parameter(hidden = true) @CookieValue(name = CookieDeSessao.NOME, required = false) String refreshToken,
			@Valid @RequestBody AlterarSenhaRequest pedido) {
		seguranca.alterarSenha(usuarioId, pedido.senhaAtual(), pedido.novaSenha(), refreshToken);
	}

	@PostMapping("/sessoes/encerrar-outras")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(
			summary = "Sai de todos os dispositivos, menos deste",
			description = "Os outros dispositivos não conseguem mais renovar a sessão. O token de acesso que eles "
					+ "já têm vale até vencer, em cerca de 10 minutos.")
	public void encerrarOutrasSessoes(
			@UsuarioLogado Long usuarioId,
			@Parameter(hidden = true) @CookieValue(name = CookieDeSessao.NOME, required = false) String refreshToken) {
		seguranca.encerrarOutrasSessoes(usuarioId, refreshToken);
	}

	@PostMapping("/encerrar-conta")
	@Operation(
			summary = "Encerra a conta",
			description = "Pede a senha e exige saldo zero (422). O histórico é mantido, e o login deixa de funcionar.")
	public ResponseEntity<Void> encerrarConta(@UsuarioLogado Long usuarioId,
			@Valid @RequestBody EncerrarContaRequest pedido) {
		seguranca.encerrarConta(usuarioId, pedido.senha());
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookieDeSessao.apagar()).build();
	}

}

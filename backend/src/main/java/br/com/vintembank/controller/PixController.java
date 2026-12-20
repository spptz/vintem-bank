package br.com.vintembank.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.CadastrarChavePixRequest;
import br.com.vintembank.dto.ChavePixResponse;
import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.dto.ConsultaPixRequest;
import br.com.vintembank.dto.TitularResponse;
import br.com.vintembank.dto.TransferenciaPixRequest;
import br.com.vintembank.service.PixService;
import br.com.vintembank.service.ResultadoIdempotente;
import br.com.vintembank.service.TransferenciaService;
import br.com.vintembank.util.ChaveIdempotencia;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/pix")
@Tag(name = "Pix", description = "Pix simulado: chaves e transferências, só entre contas do Vintém Bank")
public class PixController {

	private final PixService pixService;
	private final TransferenciaService transferenciaService;

	public PixController(PixService pixService, TransferenciaService transferenciaService) {
		this.pixService = pixService;
		this.transferenciaService = transferenciaService;
	}

	@GetMapping("/chaves")
	@Operation(summary = "As chaves da conta do usuário logado")
	public List<ChavePixResponse> listar(@UsuarioLogado Long usuarioId) {
		return pixService.listar(usuarioId);
	}

	@PostMapping("/chaves")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(
			summary = "Cadastra uma chave (até 5 por conta)",
			description = "Informe só o tipo. CPF, e-mail e telefone são os do seu cadastro; a aleatória é sorteada. "
					+ "409 se a chave já for de alguém.")
	public ChavePixResponse cadastrar(@UsuarioLogado Long usuarioId,
			@Valid @RequestBody CadastrarChavePixRequest pedido) {
		return pixService.cadastrar(usuarioId, pedido.tipo());
	}

	@DeleteMapping("/chaves/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Exclui uma chave; 404 se ela não for sua")
	public void excluir(@UsuarioLogado Long usuarioId, @PathVariable Long id) {
		pixService.excluir(usuarioId, id);
	}

	// POST, e não GET: numa URL, o CPF ou o e-mail ficariam no histórico do navegador e nos logs dos servidores.
	@PostMapping("/consultas")
	@Operation(
			summary = "Mostra quem vai receber, antes de confirmar um Pix",
			description = "404 se a chave não existe; 429 depois de muitas buscas sem resultado.")
	public TitularResponse consultar(@UsuarioLogado Long usuarioId, @Valid @RequestBody ConsultaPixRequest pedido) {
		return pixService.consultar(usuarioId, pedido.tipo(), pedido.chave());
	}

	@PostMapping("/transferencias")
	@Operation(
			summary = "Transfere para o dono de uma chave",
			description = "Envie também a conta mostrada na consulta. Se a chave tiver mudado de dono desde então, "
					+ "devolve 409 em vez de mandar o dinheiro para outra pessoa. Vale o mesmo limite das "
					+ "transferências, e o mesmo Idempotency-Key nunca transfere duas vezes.")
	public ResponseEntity<ComprovanteTransferenciaResponse> transferir(
			@UsuarioLogado Long usuarioId,
			@Parameter(in = ParameterIn.HEADER, required = true,
					description = "Chave única desta operação, de 8 a 64 caracteres (por exemplo, um UUID)",
					example = "7d1e4b2a-9c3f-4e8d-b6a1-2f3e4d5c6b7a")
			@RequestHeader(name = ChaveIdempotencia.CABECALHO, required = false) String chaveIdempotencia,
			@Valid @RequestBody TransferenciaPixRequest pedido) {

		ResultadoIdempotente<ComprovanteTransferenciaResponse> resultado = transferenciaService.transferirPorPix(
				usuarioId, pedido.tipo(), pedido.chave(), pedido.contaConfirmada(), pedido.valor(),
				pedido.comentario(), pedido.categoria(), ChaveIdempotencia.validar(chaveIdempotencia));

		return ResponseEntity.status(HttpStatus.CREATED)
				.header(ChaveIdempotencia.CABECALHO_REPETICAO, String.valueOf(resultado.repetido()))
				.body(resultado.comprovante());
	}

}

package br.com.vintembank.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.dto.TransferenciaRequest;
import br.com.vintembank.service.ResultadoIdempotente;
import br.com.vintembank.service.TransferenciaService;
import br.com.vintembank.util.ChaveIdempotencia;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/transferencias")
@Tag(name = "Transferências")
public class TransferenciaController {

	private final TransferenciaService transferenciaService;

	public TransferenciaController(TransferenciaService transferenciaService) {
		this.transferenciaService = transferenciaService;
	}

	@PostMapping
	@Operation(
			summary = "Transfere da conta do usuário logado para outra conta",
			description = "A conta de origem é sempre a do token. Das 20h às 6h (Brasília), a soma das transferências "
					+ "da noite é limitada a R$ 10.000,00. Repetir o mesmo Idempotency-Key devolve o comprovante "
					+ "original, sem transferir de novo.")
	public ResponseEntity<ComprovanteTransferenciaResponse> transferir(
			@UsuarioLogado Long usuarioId,
			@Parameter(in = ParameterIn.HEADER, required = true,
					description = "Chave única desta operação, de 8 a 64 caracteres (por exemplo, um UUID)",
					example = "7d1e4b2a-9c3f-4e8d-b6a1-2f3e4d5c6b7a")
			@RequestHeader(name = ChaveIdempotencia.CABECALHO, required = false) String chaveIdempotencia,
			@Valid @RequestBody TransferenciaRequest pedido) {

		ResultadoIdempotente<ComprovanteTransferenciaResponse> resultado = transferenciaService.transferir(
				usuarioId, pedido.contaDestino(), pedido.valor(), pedido.comentario(), pedido.categoria(),
				ChaveIdempotencia.validar(chaveIdempotencia));

		return ResponseEntity.status(HttpStatus.CREATED)
				.header(ChaveIdempotencia.CABECALHO_REPETICAO, String.valueOf(resultado.repetido()))
				.body(resultado.comprovante());
	}

}

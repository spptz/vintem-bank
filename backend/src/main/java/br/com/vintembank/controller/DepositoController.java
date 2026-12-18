package br.com.vintembank.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.ComprovanteDepositoResponse;
import br.com.vintembank.dto.DepositoRequest;
import br.com.vintembank.service.DepositoService;
import br.com.vintembank.service.DepositoService.ResultadoDeposito;
import br.com.vintembank.util.ChaveIdempotencia;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/depositos")
@Tag(name = "Depósitos")
public class DepositoController {

	/** Avisa o cliente de que a resposta é de uma repetição, e não de um depósito novo. */
	static final String CABECALHO_REPETICAO = "Idempotent-Replayed";

	private final DepositoService depositoService;

	public DepositoController(DepositoService depositoService) {
		this.depositoService = depositoService;
	}

	@PostMapping
	@Operation(
			summary = "Deposita (dinheiro fictício) na conta do usuário logado",
			description = "Repetir a requisição com o mesmo Idempotency-Key devolve o comprovante original, "
					+ "sem depositar de novo. A mesma chave com outro valor devolve 409.")
	public ResponseEntity<ComprovanteDepositoResponse> depositar(
			@UsuarioLogado Long usuarioId,
			// required = false aqui para a falta do cabeçalho cair na nossa validação, com mensagem em português.
			@Parameter(in = ParameterIn.HEADER, required = true,
					description = "Chave única desta operação, de 8 a 64 caracteres (por exemplo, um UUID)",
					example = "3f2c8a1e-6b4d-4c2a-9e7f-1a2b3c4d5e6f")
			@RequestHeader(name = ChaveIdempotencia.CABECALHO, required = false) String chaveIdempotencia,
			@Valid @RequestBody DepositoRequest pedido) {

		ResultadoDeposito resultado = depositoService.depositar(
				usuarioId, pedido.valor(), ChaveIdempotencia.validar(chaveIdempotencia));

		return ResponseEntity.status(HttpStatus.CREATED)
				.header(CABECALHO_REPETICAO, String.valueOf(resultado.repetido()))
				.body(resultado.comprovante());
	}

}

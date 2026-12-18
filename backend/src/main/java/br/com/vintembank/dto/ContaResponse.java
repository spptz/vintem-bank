package br.com.vintembank.dto;

import java.math.BigDecimal;

import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.StatusConta;
import io.swagger.v3.oas.annotations.media.Schema;

public record ContaResponse(
		@Schema(example = "482913-1") String numero,
		@Schema(example = "0.00") BigDecimal saldo,
		StatusConta status) {

	public static ContaResponse de(Conta conta) {
		return new ContaResponse(conta.getNumero(), conta.getSaldo(), conta.getStatus());
	}

}

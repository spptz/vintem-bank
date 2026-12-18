package br.com.vintembank.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/**
 * Note que não existe campo "conta": o depósito vai sempre para a conta do usuário logado,
 * descoberta pelo token. Assim ninguém deposita (ou, na transferência, saca) da conta de outro.
 */
public record DepositoRequest(

		@Schema(description = "Em reais, com até 2 casas decimais", example = "150.00")
		@NotNull(message = "Informe o valor.")
		@DecimalMin(value = "0.01", message = "O valor precisa ser maior que zero.")
		@Digits(integer = 17, fraction = 2, message = "Use no máximo 2 casas decimais.")
		BigDecimal valor) {
}

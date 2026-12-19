package br.com.vintembank.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record AlterarLimiteRequest(

		@Schema(description = "O novo limite diário. Zero impede qualquer transferência.", example = "5000.00")
		@NotNull(message = "Informe o limite.")
		@DecimalMin(value = "0.00", message = "O limite não pode ser negativo.")
		@Digits(integer = 17, fraction = 2, message = "Use no máximo 2 casas decimais.")
		BigDecimal valor,

		@Schema(description = "Obrigatória só para aumentar", example = "senhaForte123")
		String senhaAtual) {

	@Override
	public String toString() {
		return "AlterarLimiteRequest[***]";
	}

}

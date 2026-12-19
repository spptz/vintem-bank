package br.com.vintembank.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record EncerrarContaRequest(

		@Schema(description = "A senha atual, para confirmar", example = "senhaForte123")
		@NotBlank(message = "Informe a senha.")
		String senha) {

	@Override
	public String toString() {
		return "EncerrarContaRequest[***]";
	}

}

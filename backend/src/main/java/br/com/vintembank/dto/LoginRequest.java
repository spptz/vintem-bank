package br.com.vintembank.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

		@Schema(description = "E-mail ou CPF (com ou sem pontuação)", example = "maria@exemplo.com")
		@NotBlank(message = "Informe o e-mail ou o CPF.")
		String identificador,

		@Schema(example = "senhaForte123")
		@NotBlank(message = "Informe a senha.")
		String senha) {

	public LoginRequest {
		identificador = identificador == null ? null : identificador.strip();
	}

	// Não mostra senha nem identificador (que pode ser um CPF) em logs.
	@Override
	public String toString() {
		return "LoginRequest[***]";
	}

}

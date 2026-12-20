package br.com.vintembank.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record MarcarComoLidasRequest(
		@Schema(description = "O maior id que a pessoa viu. Um aviso que chegue depois disso continua não lido",
				example = "42")
		@NotNull(message = "Informe até qual aviso.")
		Long ate) {
}

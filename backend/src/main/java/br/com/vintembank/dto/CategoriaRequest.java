package br.com.vintembank.dto;

import br.com.vintembank.entity.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CategoriaRequest(
		@Schema(example = "LAZER")
		@NotNull(message = "Informe a categoria.")
		Categoria categoria) {
}

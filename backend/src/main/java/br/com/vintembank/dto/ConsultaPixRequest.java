package br.com.vintembank.dto;

import br.com.vintembank.entity.TipoChavePix;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConsultaPixRequest(

		@Schema(description = "Obrigatório, porque um CPF e um celular têm os mesmos 11 dígitos", example = "EMAIL")
		@NotNull(message = "Informe o tipo da chave.")
		TipoChavePix tipo,

		@Schema(example = "maria@exemplo.com")
		@NotBlank(message = "Informe a chave.")
		@Size(max = 254, message = "Chave longa demais.")
		String chave) {

	@Override
	public String toString() {
		return "ConsultaPixRequest[tipo=" + tipo + "]";
	}

}

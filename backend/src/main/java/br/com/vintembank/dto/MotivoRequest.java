package br.com.vintembank.dto;

import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Por que o administrador está fazendo isto. Fica no registro para sempre. */
public record MotivoRequest(
		@Schema(example = "Golpe relatado pela vítima por telefone, protocolo 2026-1234")
		@NotBlank(message = "Informe o motivo.")
		@Size(max = 200, message = "O motivo pode ter no máximo 200 caracteres.")
		String motivo) {

	public MotivoRequest {
		motivo = Normalizacao.umaLinha(motivo);
	}

}

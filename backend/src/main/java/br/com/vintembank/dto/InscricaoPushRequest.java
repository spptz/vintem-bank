package br.com.vintembank.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** O que o navegador devolve em pushManager.subscribe(), do jeito que ele devolve (subscription.toJSON()). */
public record InscricaoPushRequest(
		@Schema(example = "https://web.push.apple.com/QGu1Z0...")
		@NotBlank(message = "Informe o endpoint.")
		@Size(max = 1000, message = "Endpoint longo demais.")
		String endpoint,

		@NotNull(message = "Informe as chaves.")
		@Valid
		Chaves keys) {

	public record Chaves(
			@NotBlank(message = "Informe a chave p256dh.") @Size(max = 100) String p256dh,
			@NotBlank(message = "Informe o segredo auth.") @Size(max = 50) String auth) {
	}

	// O endpoint dá acesso ao aparelho: não vai para log.
	@Override
	public String toString() {
		return "InscricaoPushRequest[***]";
	}

}

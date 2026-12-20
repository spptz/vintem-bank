package br.com.vintembank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record ChavePushResponse(
		@Schema(description = "A chave pública VAPID, em base64url, para o pushManager.subscribe() do navegador")
		String chave) {
}

package br.com.vintembank.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

public record FotoResponse(
		@Schema(description = "Quando a foto foi salva (UTC). Muda a cada foto nova.") Instant fotoAtualizadaEm) {
}

package br.com.vintembank.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record AdminContaDetalheResponse(
		AdminContaResponse conta,
		@Schema(description = "Os últimos bloqueios, desbloqueios e estornos desta conta, com o motivo")
		List<AcaoAdminResponse> historico) {
}

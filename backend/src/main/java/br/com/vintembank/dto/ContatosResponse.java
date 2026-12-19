package br.com.vintembank.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record ContatosResponse(
		@Schema(description = "Salvos pela pessoa, em ordem alfabética") List<ContatoResponse> salvos,
		@Schema(description = "Os últimos para quem ela transferiu e que ainda não salvou") List<Recente> recentes) {

	public record Recente(
			@Schema(example = "Maria da Silva") String nome,
			@Schema(example = "482913-1") String conta) {
	}

}

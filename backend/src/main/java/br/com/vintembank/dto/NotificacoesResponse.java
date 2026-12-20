package br.com.vintembank.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** Uma página de avisos, do mais recente para o mais antigo. */
public record NotificacoesResponse(
		List<NotificacaoResponse> itens,
		@Schema(description = "Página atual (começa em 1)", example = "1") int pagina,
		@Schema(example = "3") int totalPaginas,
		@Schema(description = "Em todas as páginas", example = "2") long naoLidas) {
}

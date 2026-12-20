package br.com.vintembank.dto;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** O cadastro e o histórico do usuário, para ele baixar (direito de acesso da LGPD, art. 18). */
public record MeusDadosResponse(
		@Schema(description = "Quando este arquivo foi gerado (UTC)") Instant geradoEm,
		@Schema(description = "Quando o cadastro foi feito (UTC)") Instant clienteDesde,
		PerfilResponse cadastro,
		@Schema(description = "Foto de perfil, um JPEG em Base64; nulo se não há foto") byte[] foto,
		List<ChavePixResponse> chavesPix,
		List<ContatoResponse> contatos,
		ContaResponse conta,
		@Schema(description = "Histórico completo, do mais recente para o mais antigo")
		List<ExtratoResponse.Item> lancamentos,
		@Schema(description = "Avisos dos últimos 90 dias") List<NotificacaoResponse> notificacoes) {

	@Override
	public String toString() {
		return "MeusDadosResponse[***]";
	}

}

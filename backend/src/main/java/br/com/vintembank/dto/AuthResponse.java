package br.com.vintembank.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/** Resposta do cadastro e do login: o token e os dados para o front montar a tela inicial. */
public record AuthResponse(
		String token,
		@Schema(example = "Bearer") String tipo,
		@Schema(description = "Quando o token deixa de valer (UTC)") Instant expiraEm,
		UsuarioResponse usuario,
		ContaResponse conta) {

	// O token dá acesso à conta, então não pode aparecer em logs.
	@Override
	public String toString() {
		return "AuthResponse[usuario=" + usuario + ", conta=" + conta + "]";
	}

}

package br.com.vintembank.dto;

import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record RenomearContatoRequest(

		@Schema(description = "Vazio para tirar o apelido e voltar ao nome do titular", example = "Mãe")
		@Size(max = 40, message = "O apelido pode ter no máximo 40 caracteres.")
		String apelido) {

	public RenomearContatoRequest {
		apelido = Normalizacao.umaLinha(apelido);
	}

	@Override
	public String toString() {
		return "RenomearContatoRequest[***]";
	}

}

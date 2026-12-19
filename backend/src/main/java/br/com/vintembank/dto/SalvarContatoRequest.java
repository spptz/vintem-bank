package br.com.vintembank.dto;

import br.com.vintembank.util.Normalizacao;
import br.com.vintembank.validacao.NumeroDeConta;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SalvarContatoRequest(

		@Schema(example = "482913-1")
		@NotBlank(message = "Informe a conta.")
		@NumeroDeConta
		String conta,

		@Schema(description = "Opcional", example = "Mãe")
		@Size(max = 40, message = "O apelido pode ter no máximo 40 caracteres.")
		String apelido) {

	public SalvarContatoRequest {
		conta = Normalizacao.semEspacosNasPontas(conta);
		apelido = Normalizacao.umaLinha(apelido);
	}

	@Override
	public String toString() {
		return "SalvarContatoRequest[***]";
	}

}

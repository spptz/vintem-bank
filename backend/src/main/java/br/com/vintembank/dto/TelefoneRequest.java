package br.com.vintembank.dto;

import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TelefoneRequest(

		// Um DDD que existe (não há 20, 52 ou 90, por exemplo), e depois um celular (9 dígitos, começando em 9) ou um fixo (8 dígitos, de 2 a 5).
		// O "^$|" deixa o campo vazio só com a mensagem do @NotBlank, em vez de duas.
		@Schema(description = "Com DDD, com ou sem pontuação", example = "(31) 99999-0000")
		@NotBlank(message = "Informe o telefone.")
		@Pattern(regexp = "^$|^\\(?(1[1-9]|2[12478]|3[1-578]|4[1-9]|5[1345]|6[1-9]|7[134579]|8[1-9]|9[1-9])\\)? ?(9\\d{4}|[2-5]\\d{3})[- ]?\\d{4}$",
				message = "Telefone inválido. Informe o DDD e o número, como (31) 99999-0000.")
		String telefone) {

	public TelefoneRequest {
		telefone = Normalizacao.semEspacosNasPontas(telefone);
	}

	// Telefone é dado pessoal: não aparece em log.
	@Override
	public String toString() {
		return "TelefoneRequest[***]";
	}

}

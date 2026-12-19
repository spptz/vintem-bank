package br.com.vintembank.dto;

import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** PATCH: campo ausente (null) significa "não mexa". Por isso nenhum é obrigatório. */
public record AlterarPerfilRequest(

		// @NotBlank recusaria o null. Este @Pattern aceita null, mas não aceita texto vazio.
		@Schema(example = "Maria da Silva Souza")
		@Pattern(regexp = ".+", message = "Informe o nome.")
		@Size(max = 120, message = "O nome pode ter no máximo 120 caracteres.")
		String nome,

		@Schema(example = "maria.souza@exemplo.com")
		@Pattern(regexp = ".+", message = "Informe o e-mail.")
		@Email(message = "E-mail inválido.")
		@Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
		String email,

		@Schema(description = "Obrigatória só para trocar o e-mail, que também é o login", example = "senhaForte123")
		String senhaAtual) {

	public AlterarPerfilRequest {
		nome = Normalizacao.semEspacosNasPontas(nome);
		email = Normalizacao.semEspacosNasPontas(email);
	}

	@Override
	public String toString() {
		return "AlterarPerfilRequest[***]";
	}

}

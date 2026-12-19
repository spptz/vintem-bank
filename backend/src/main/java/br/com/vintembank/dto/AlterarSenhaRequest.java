package br.com.vintembank.dto;

import br.com.vintembank.validacao.SenhaForte;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record AlterarSenhaRequest(

		@Schema(example = "senhaForte123")
		@NotBlank(message = "Informe a senha atual.")
		String senhaAtual,

		@Schema(example = "outraSenha456")
		@SenhaForte
		String novaSenha) {

	@Override
	public String toString() {
		return "AlterarSenhaRequest[***]";
	}

}

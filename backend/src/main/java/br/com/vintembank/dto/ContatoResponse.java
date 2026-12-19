package br.com.vintembank.dto;

import br.com.vintembank.entity.Contato;
import io.swagger.v3.oas.annotations.media.Schema;

/** Nome e número da conta bastam para reconhecer a pessoa. O CPF mascarado só aparece na confirmação. */
public record ContatoResponse(
		Long id,
		@Schema(description = "Nulo se a pessoa não deu apelido", example = "Mãe") String apelido,
		@Schema(description = "Nome do titular da conta", example = "Maria da Silva") String nome,
		@Schema(example = "482913-1") String conta) {

	public static ContatoResponse de(Contato contato) {
		return new ContatoResponse(contato.getId(), contato.getApelido(),
				contato.getContaContato().getUsuario().getNome(), contato.getContaContato().getNumero());
	}

	@Override
	public String toString() {
		return "ContatoResponse[id=" + id + "]";
	}

}

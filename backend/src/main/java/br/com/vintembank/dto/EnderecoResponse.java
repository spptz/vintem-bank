package br.com.vintembank.dto;

import br.com.vintembank.entity.Endereco;
import io.swagger.v3.oas.annotations.media.Schema;

public record EnderecoResponse(
		@Schema(description = "Somente dígitos", example = "30535901") String cep,
		@Schema(example = "Avenida Dom José Gaspar") String logradouro,
		@Schema(example = "500") String numero,
		@Schema(description = "Nulo quando não informado", example = "Prédio 34") String complemento,
		@Schema(example = "Coração Eucarístico") String bairro,
		@Schema(example = "Belo Horizonte") String cidade,
		@Schema(example = "MG") String uf) {

	public static EnderecoResponse de(Endereco endereco) {
		return new EnderecoResponse(endereco.getCep(), endereco.getLogradouro(), endereco.getNumero(),
				endereco.getComplemento(), endereco.getBairro(), endereco.getCidade(), endereco.getUf());
	}

	@Override
	public String toString() {
		return "EnderecoResponse[***]";
	}

}

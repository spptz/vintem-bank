package br.com.vintembank.dto;

import java.util.Locale;

import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** O "^$|" nos padrões deixa o campo vazio só com a mensagem do @NotBlank, em vez de duas. */
public record EnderecoRequest(

		@Schema(description = "Com ou sem hífen", example = "30535-901")
		@NotBlank(message = "Informe o CEP.")
		@Pattern(regexp = "^$|^\\d{5}-?\\d{3}$", message = "CEP inválido. Use o formato 00000-000.")
		String cep,

		@Schema(example = "Avenida Dom José Gaspar")
		@NotBlank(message = "Informe a rua ou avenida.")
		@Size(max = 150, message = "A rua pode ter no máximo 150 caracteres.")
		String logradouro,

		@Schema(description = "Texto, porque existe \"S/N\"", example = "500")
		@NotBlank(message = "Informe o número (ou S/N).")
		@Size(max = 10, message = "O número pode ter no máximo 10 caracteres.")
		String numero,

		@Schema(description = "Opcional", example = "Prédio 34")
		@Size(max = 60, message = "O complemento pode ter no máximo 60 caracteres.")
		String complemento,

		@Schema(example = "Coração Eucarístico")
		@NotBlank(message = "Informe o bairro.")
		@Size(max = 80, message = "O bairro pode ter no máximo 80 caracteres.")
		String bairro,

		@Schema(example = "Belo Horizonte")
		@NotBlank(message = "Informe a cidade.")
		@Size(max = 80, message = "A cidade pode ter no máximo 80 caracteres.")
		String cidade,

		@Schema(example = "MG")
		@NotBlank(message = "Informe o estado.")
		@Pattern(regexp = "^$|^(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)$",
				message = "Estado inválido. Use a sigla, como MG.")
		String uf) {

	public EnderecoRequest {
		cep = Normalizacao.semEspacosNasPontas(cep);
		logradouro = Normalizacao.semEspacosNasPontas(logradouro);
		numero = Normalizacao.semEspacosNasPontas(numero);
		complemento = complemento == null || complemento.isBlank() ? null : complemento.strip();
		bairro = Normalizacao.semEspacosNasPontas(bairro);
		cidade = Normalizacao.semEspacosNasPontas(cidade);
		uf = uf == null ? null : uf.strip().toUpperCase(Locale.ROOT);
	}

	// Endereço é dado pessoal: não aparece em log.
	@Override
	public String toString() {
		return "EnderecoRequest[***]";
	}

}

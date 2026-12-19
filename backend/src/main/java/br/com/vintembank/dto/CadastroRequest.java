package br.com.vintembank.dto;

import org.hibernate.validator.constraints.br.CPF;

import br.com.vintembank.util.Normalizacao;
import br.com.vintembank.validacao.SenhaForte;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroRequest(

		@Schema(example = "Maria da Silva")
		@NotBlank(message = "Informe o nome.")
		@Size(max = 120, message = "O nome pode ter no máximo 120 caracteres.")
		String nome,

		@Schema(description = "Com ou sem pontuação", example = "529.982.247-25")
		@NotBlank(message = "Informe o CPF.")
		@CPF(message = "CPF inválido.")
		String cpf,

		@Schema(example = "maria@exemplo.com")
		@NotBlank(message = "Informe o e-mail.")
		@Email(message = "E-mail inválido.")
		@Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
		String email,

		@Schema(example = "senhaForte123")
		@SenhaForte
		String senha) {

	// Construtor compacto: roda antes da validação. Tira espaços das pontas (comum ao colar um texto).
	// A senha fica como foi digitada, porque espaço também pode fazer parte dela.
	public CadastroRequest {
		nome = Normalizacao.semEspacosNasPontas(nome);
		cpf = Normalizacao.semEspacosNasPontas(cpf);
		email = Normalizacao.semEspacosNasPontas(email);
	}

	// Sem isto, a senha apareceria em qualquer log que imprimisse o objeto.
	@Override
	public String toString() {
		return "CadastroRequest[nome=" + nome + ", email=" + email + "]";
	}

}

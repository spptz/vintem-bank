package br.com.vintembank.dto;

import org.hibernate.validator.constraints.br.CPF;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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

		// O BCrypt só considera os primeiros 72 bytes da senha, por isso o limite.
		@Schema(example = "senhaForte123")
		@NotBlank(message = "Informe a senha.")
		@Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
		@Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).*$", message = "A senha deve ter pelo menos uma letra e um número.")
		String senha) {

	// Construtor compacto: roda antes da validação. Tira espaços das pontas (comum ao colar um texto).
	// A senha fica como foi digitada, porque espaço também pode fazer parte dela.
	public CadastroRequest {
		nome = semEspacosNasPontas(nome);
		cpf = semEspacosNasPontas(cpf);
		email = semEspacosNasPontas(email);
	}

	private static String semEspacosNasPontas(String texto) {
		return texto == null ? null : texto.strip();
	}

	// Sem isto, a senha apareceria em qualquer log que imprimisse o objeto.
	@Override
	public String toString() {
		return "CadastroRequest[nome=" + nome + ", email=" + email + "]";
	}

}

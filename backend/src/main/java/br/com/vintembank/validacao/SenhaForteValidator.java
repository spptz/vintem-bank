package br.com.vintembank.validacao;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Confere o tamanho da senha em bytes. Um "ç" conta como 1 caractere, mas ocupa 2 bytes em UTF-8,
 * então uma senha de 60 caracteres pode passar no @Size e mesmo assim estourar o limite do BCrypt.
 */
public class SenhaForteValidator implements ConstraintValidator<SenhaForte, String> {

	@Override
	public boolean isValid(String senha, ConstraintValidatorContext contexto) {
		// Nula ou com caracteres demais: quem reclama é o @NotBlank ou o @Size, para não dar duas mensagens.
		if (senha == null || senha.length() > SenhaForte.MAXIMO) {
			return true;
		}
		return senha.getBytes(StandardCharsets.UTF_8).length <= SenhaForte.MAXIMO;
	}

}

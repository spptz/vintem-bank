package br.com.vintembank.validacao;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * As regras de uma senha nova, num lugar só: valem no cadastro e na troca de senha.
 *
 * É uma validação composta: quem usa @SenhaForte ganha também as anotações abaixo, cada uma com a
 * própria mensagem. O SenhaForteValidator confere o que falta: o limite de 72 bytes do BCrypt.
 */
@NotBlank(message = "Informe a senha.")
@Size(min = 8, max = SenhaForte.MAXIMO, message = "A senha deve ter entre 8 e 72 caracteres.")
@Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).*$", message = "A senha deve ter pelo menos uma letra e um número.")
@Documented
@Constraint(validatedBy = SenhaForteValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
public @interface SenhaForte {

	/** O BCrypt não aceita mais do que 72 bytes. */
	int MAXIMO = 72;

	String message() default "Senha longa demais. Letras com acento e emojis ocupam mais espaço: use menos caracteres.";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}

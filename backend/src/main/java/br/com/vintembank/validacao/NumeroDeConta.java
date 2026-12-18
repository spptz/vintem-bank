package br.com.vintembank.validacao;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Uma validação própria do Bean Validation, usada igual a @NotBlank ou @Email:
 * confere o formato 000000-0 e o dígito verificador do número da conta.
 *
 * Toda anotação de validação precisa destes três atributos (message, groups e payload),
 * e o @Constraint aponta para a classe que faz a conferência de fato.
 */
@Documented
@Constraint(validatedBy = NumeroDeContaValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
public @interface NumeroDeConta {

	String message() default "Número de conta inválido. Confira os dígitos (formato 000000-0).";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}

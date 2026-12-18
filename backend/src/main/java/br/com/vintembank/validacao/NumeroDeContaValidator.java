package br.com.vintembank.validacao;

import br.com.vintembank.service.GeradorNumeroConta;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NumeroDeContaValidator implements ConstraintValidator<NumeroDeConta, String> {

	@Override
	public boolean isValid(String numero, ConstraintValidatorContext contexto) {
		// Vazio fica por conta do @NotBlank. Assim cada problema tem uma mensagem só.
		if (numero == null || numero.isBlank()) {
			return true;
		}
		return GeradorNumeroConta.ehValido(numero.strip());
	}

}

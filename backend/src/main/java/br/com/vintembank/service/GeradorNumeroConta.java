package br.com.vintembank.service;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

import org.springframework.stereotype.Component;

/**
 * Gera números de conta no formato 000000-0: seis dígitos aleatórios e um dígito verificador (módulo 11).
 * O dígito verificador pega erros de digitação: se alguém trocar um número, a conta deixa de ser válida.
 */
@Component
public class GeradorNumeroConta {

	private static final int QUANTIDADE_DE_DIGITOS = 6;

	private final RandomGenerator aleatorio;

	public GeradorNumeroConta() {
		this(new SecureRandom());
	}

	GeradorNumeroConta(RandomGenerator aleatorio) {
		this.aleatorio = aleatorio;
	}

	public String gerar() {
		String digitos = "%06d".formatted(aleatorio.nextInt(1_000_000));
		return digitos + "-" + calcularDigitoVerificador(digitos);
	}

	/** Confere o formato e o dígito verificador. Vai ser usado para validar a conta de destino. */
	public static boolean ehValido(String numero) {
		if (numero == null || !numero.matches("\\d{6}-\\d")) {
			return false;
		}
		String digitos = numero.substring(0, QUANTIDADE_DE_DIGITOS);
		int informado = numero.charAt(numero.length() - 1) - '0';
		return calcularDigitoVerificador(digitos) == informado;
	}

	/**
	 * Módulo 11: multiplica cada dígito, da direita para a esquerda, pelos pesos 2, 3, 4...
	 * O dígito é 11 menos o resto da soma por 11. Se der 10 ou 11, vira 0.
	 */
	public static int calcularDigitoVerificador(String digitos) {
		int soma = 0;
		int peso = 2;
		for (int i = digitos.length() - 1; i >= 0; i--) {
			soma += (digitos.charAt(i) - '0') * peso;
			peso++;
		}
		int digito = 11 - (soma % 11);
		return digito >= 10 ? 0 : digito;
	}

}

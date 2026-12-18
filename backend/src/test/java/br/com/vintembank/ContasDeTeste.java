package br.com.vintembank;

import org.springframework.jdbc.core.JdbcTemplate;

import br.com.vintembank.service.GeradorNumeroConta;

/** Auxiliares para números de conta nos testes. */
public final class ContasDeTeste {

	private ContasDeTeste() {
	}

	/** Um número com dígito verificador válido que não pertence a nenhuma conta do banco. */
	public static String numeroQueNaoExiste(JdbcTemplate jdbc) {
		for (int i = 0; i < 1_000_000; i++) {
			String digitos = "%06d".formatted(i);
			String numero = digitos + "-" + GeradorNumeroConta.calcularDigitoVerificador(digitos);
			if (jdbc.queryForObject("SELECT COUNT(*) FROM conta WHERE numero = ?", Integer.class, numero) == 0) {
				return numero;
			}
		}
		throw new IllegalStateException("Nenhum número de conta livre.");
	}

	/** O mesmo número com o dígito verificador trocado: formato certo, conta inválida. */
	public static String comDigitoErrado(String numero) {
		int digito = numero.charAt(numero.length() - 1) - '0';
		return numero.substring(0, numero.length() - 1) + ((digito + 1) % 10);
	}

}

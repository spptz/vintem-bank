package br.com.vintembank;

/** Gera CPFs matematicamente válidos (mas falsos) para os testes. */
public final class CpfsDeTeste {

	private CpfsDeTeste() {
	}

	/** Cada semente gera um CPF diferente, sempre só com dígitos. Ex.: gerar(1). */
	public static String gerar(int semente) {
		String base = "%09d".formatted(123_456_000 + semente);
		int primeiro = digito(base, 10);
		int segundo = digito(base + primeiro, 11);
		return base + primeiro + segundo;
	}

	/** "52998224725" vira "529.982.247-25". */
	public static String formatar(String cpf) {
		return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
	}

	private static int digito(String digitos, int pesoInicial) {
		int soma = 0;
		for (int i = 0; i < digitos.length(); i++) {
			soma += (digitos.charAt(i) - '0') * (pesoInicial - i);
		}
		int resto = soma % 11;
		return resto < 2 ? 0 : 11 - resto;
	}

}

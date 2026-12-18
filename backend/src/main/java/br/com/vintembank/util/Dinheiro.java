package br.com.vintembank.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Formata valores em reais para mensagens: 10000.00 vira "R$ 10.000,00". */
public final class Dinheiro {

	private static final Locale BRASIL = Locale.of("pt", "BR");

	private Dinheiro() {
	}

	public static String formatar(BigDecimal valor) {
		// O Java põe um espaço "não separável" (U+00A0) depois do R$. Trocamos por um espaço comum.
		return NumberFormat.getCurrencyInstance(BRASIL).format(valor).replace(' ', ' ');
	}

}

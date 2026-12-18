package br.com.vintembank.util;

import java.util.regex.Pattern;

import br.com.vintembank.exception.RequisicaoInvalidaException;

/**
 * Valida o cabeçalho Idempotency-Key.
 *
 * O cliente gera uma chave única para cada operação (um UUID, por exemplo) e a reenvia se precisar
 * repetir a mesma requisição, como depois de uma queda de conexão. O servidor reconhece a chave e
 * devolve o resultado original em vez de executar de novo. Por isso ela é obrigatória.
 */
public final class ChaveIdempotencia {

	public static final String CABECALHO = "Idempotency-Key";

	/** Na resposta: avisa o cliente de que ela é de uma repetição, e não de uma operação nova. */
	public static final String CABECALHO_REPETICAO = "Idempotent-Replayed";

	/** Letras, números, hífen e sublinhado; de 8 a 64 caracteres (o tamanho da coluna no banco). */
	private static final Pattern FORMATO = Pattern.compile("^[A-Za-z0-9_-]{8,64}$");

	private ChaveIdempotencia() {
	}

	public static String validar(String chave) {
		if (chave == null || chave.isBlank()) {
			throw new RequisicaoInvalidaException(
					"Envie o cabeçalho " + CABECALHO + " com uma chave única para esta operação (por exemplo, um UUID).");
		}
		String limpa = chave.strip();
		if (!FORMATO.matcher(limpa).matches()) {
			throw new RequisicaoInvalidaException(
					"O cabeçalho " + CABECALHO + " deve ter de 8 a 64 caracteres, só com letras, números, hífen ou sublinhado.");
		}
		return limpa;
	}

}

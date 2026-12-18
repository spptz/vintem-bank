package br.com.vintembank.service;

/**
 * O resultado de uma operação com chave de idempotência.
 *
 * @param comprovante o comprovante da operação
 * @param repetido    true se a chave já tinha sido usada e este é o comprovante original
 *                    (nada foi executado de novo); false se a operação aconteceu agora
 */
public record ResultadoIdempotente<T>(T comprovante, boolean repetido) {

	public static <T> ResultadoIdempotente<T> novo(T comprovante) {
		return new ResultadoIdempotente<>(comprovante, false);
	}

	public static <T> ResultadoIdempotente<T> repeticao(T comprovante) {
		return new ResultadoIdempotente<>(comprovante, true);
	}

}

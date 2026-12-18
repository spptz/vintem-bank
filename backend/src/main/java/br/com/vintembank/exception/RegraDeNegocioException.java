package br.com.vintembank.exception;

/**
 * A requisição está bem formada, mas uma regra de negócio impede a operação
 * (conta bloqueada, valor acima do teto etc.). Vira HTTP 422 Unprocessable Content.
 *
 * Compare com o 400: lá a requisição em si está errada (campo faltando, valor negativo, JSON quebrado).
 */
public class RegraDeNegocioException extends RuntimeException {

	public RegraDeNegocioException(String mensagem) {
		super(mensagem);
	}

}

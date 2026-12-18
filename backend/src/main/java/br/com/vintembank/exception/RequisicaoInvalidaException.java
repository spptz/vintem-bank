package br.com.vintembank.exception;

/** A requisição está malformada de um jeito que a validação automática não pega. Vira HTTP 400. */
public class RequisicaoInvalidaException extends RuntimeException {

	public RequisicaoInvalidaException(String mensagem) {
		super(mensagem);
	}

}

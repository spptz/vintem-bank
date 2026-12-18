package br.com.vintembank.exception;

/** Login de uma conta ENCERRADA, com a senha certa. Vira HTTP 403. */
public class ContaEncerradaException extends RuntimeException {

	public ContaEncerradaException() {
		super("Esta conta foi encerrada e não pode mais ser acessada.");
	}

}

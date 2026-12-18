package br.com.vintembank.exception;

/** O pedido conflita com algo que já existe (por exemplo, CPF já cadastrado). Vira HTTP 409. */
public class ConflitoException extends RuntimeException {

	public ConflitoException(String mensagem) {
		super(mensagem);
	}

}

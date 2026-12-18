package br.com.vintembank.exception;

/** O que foi pedido pela URL não existe (por exemplo, GET /contas/{numero} de uma conta inexistente). Vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

	public RecursoNaoEncontradoException(String mensagem) {
		super(mensagem);
	}

}

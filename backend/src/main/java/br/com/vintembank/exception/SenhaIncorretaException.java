package br.com.vintembank.exception;

/**
 * Quem já está logado errou a própria senha ao confirmar uma operação (trocar a senha, encerrar a conta).
 *
 * Vira HTTP 422, e não 401: o token de acesso está certo, e para o front 401 significa "token vencido".
 * Com 401, ele renovaria a sessão e repetiria o pedido sozinho, gastando duas tentativas de uma vez.
 */
public class SenhaIncorretaException extends RuntimeException {

	private final String campo;

	/** @param campo o campo do formulário em que a senha foi digitada, para o front mostrar o erro nele */
	public SenhaIncorretaException(String campo) {
		super("Senha incorreta.");
		this.campo = campo;
	}

	public String getCampo() {
		return campo;
	}

}

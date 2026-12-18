package br.com.vintembank.exception;

/**
 * O refresh token acabou de ser usado por outra requisição (outra aba renovando ao mesmo tempo).
 * Não é roubo: o navegador já recebeu o token novo, então basta tentar de novo. Vira HTTP 409.
 */
public class RenovacaoConcorrenteException extends RuntimeException {

	public RenovacaoConcorrenteException() {
		super("A sessão acabou de ser renovada por outra aba. Tente de novo.");
	}

}

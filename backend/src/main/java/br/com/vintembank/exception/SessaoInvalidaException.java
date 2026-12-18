package br.com.vintembank.exception;

/**
 * O refresh token não serve mais: não existe, expirou, foi revogado (logout) ou foi reusado
 * (suspeita de roubo). O usuário precisa entrar de novo com a senha. Vira HTTP 401.
 */
public class SessaoInvalidaException extends RuntimeException {

	public SessaoInvalidaException() {
		super("Sua sessão terminou. Entre de novo.");
	}

}

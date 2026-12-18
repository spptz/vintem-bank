package br.com.vintembank.exception;

import java.time.Duration;

/** Login bloqueado por excesso de senhas erradas. Vira HTTP 429, com o cabeçalho Retry-After. */
public class LoginBloqueadoException extends RuntimeException {

	private final Duration tempoRestante;

	public LoginBloqueadoException(Duration tempoRestante) {
		super("Login bloqueado por excesso de tentativas.");
		this.tempoRestante = tempoRestante;
	}

	public Duration getTempoRestante() {
		return tempoRestante;
	}

	/** Arredonda para cima: faltando 30 segundos, a mensagem diz "1 minuto", e não "0 minutos". */
	public long minutosRestantes() {
		long segundos = Math.max(tempoRestante.toSeconds(), 1);
		return (segundos + 59) / 60;
	}

}

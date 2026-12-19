package br.com.vintembank.exception;

import java.time.Duration;

/** Um mesmo endereço de internet passou do limite de cadastros ou de tentativas. Vira HTTP 429. */
public class MuitasRequisicoesException extends RuntimeException {

	private final Duration espera;

	/** @param motivo o começo da mensagem, sem ponto final. Ex.: "Muitas contas criadas a partir desta rede" */
	public MuitasRequisicoesException(String motivo, Duration espera) {
		super(motivo);
		this.espera = espera;
	}

	public Duration getEspera() {
		return espera;
	}

}

package br.com.vintembank;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Um relógio que os testes podem "parar" numa hora escolhida.
 *
 * Por padrão, funciona como um relógio normal. Um teste pode chamar, por exemplo,
 * fixarEmBrasilia("2026-12-18T23:00") para testar o limite noturno a qualquer hora do dia,
 * e voltarAoNormal() no fim.
 */
public class RelogioDeTeste extends Clock {

	public static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

	/** volatile: os testes de concorrência leem este campo de várias threads. */
	private volatile Instant fixo;

	public void fixarEm(Instant instante) {
		this.fixo = instante;
	}

	/** Ex.: fixarEmBrasilia("2026-12-18T23:00") */
	public void fixarEmBrasilia(String dataHora) {
		fixarEm(LocalDateTime.parse(dataHora).atZone(BRASILIA).toInstant());
	}

	public void voltarAoNormal() {
		this.fixo = null;
	}

	@Override
	public Instant instant() {
		Instant agora = fixo;
		return agora != null ? agora : Instant.now();
	}

	@Override
	public ZoneId getZone() {
		return ZoneOffset.UTC;
	}

	@Override
	public Clock withZone(ZoneId zona) {
		return this; // a aplicação só usa instant(), que não depende de fuso
	}

}

package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JanelaNoturnaTest {

	private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
	private final JanelaNoturna janela = new JanelaNoturna(20, 6, BRASILIA);

	/**
	 * @ParameterizedTest roda o mesmo teste uma vez para cada linha do @CsvSource.
	 * Cada linha: hora atual em Brasília ; quando a noite começou (vazio = é dia).
	 */
	@ParameterizedTest(name = "{0} → {1}")
	@CsvSource(delimiter = ';', value = {
			"2026-12-18T19:59:59 ;",
			"2026-12-18T20:00    ; 2026-12-18T20:00",
			"2026-12-18T23:30    ; 2026-12-18T20:00",
			"2026-12-19T00:00    ; 2026-12-18T20:00",
			"2026-12-19T05:59:59 ; 2026-12-18T20:00",
			"2026-12-19T06:00    ;",
			"2026-12-19T14:00    ;",
	})
	void sabeSeEhNoiteEQuandoANoiteComecou(String agora, String inicioEsperado) {
		var inicio = janela.inicioDaNoiteAtual(emBrasilia(agora));

		if (inicioEsperado == null) {
			assertThat(inicio).isEmpty();
		} else {
			assertThat(inicio).contains(emBrasilia(inicioEsperado));
		}
	}

	@Test
	void usaOHorarioDeBrasiliaMesmoComOServidorEmUtc() {
		// 23h30 UTC = 20h30 em Brasília (UTC−3): já é noite lá.
		Instant vinteETresEMeiaUtc = Instant.parse("2026-12-18T23:30:00Z");

		assertThat(janela.inicioDaNoiteAtual(vinteETresEMeiaUtc)).contains(emBrasilia("2026-12-18T20:00"));
	}

	@Test
	void recusaJanelaQueNaoAtravessaAMeiaNoite() {
		assertThatThrownBy(() -> new JanelaNoturna(6, 20, BRASILIA)).isInstanceOf(IllegalArgumentException.class);
	}

	private static Instant emBrasilia(String dataHora) {
		return LocalDateTime.parse(dataHora.strip()).atZone(BRASILIA).toInstant();
	}

}

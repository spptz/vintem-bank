package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import br.com.vintembank.Concorrencia;

class JanelaPorOrigemTest {

	private static final Instant MEIO_DIA = Instant.parse("2026-12-19T12:00:00Z");

	private final JanelaPorOrigem janela = new JanelaPorOrigem(3, Duration.ofHours(1));

	@Test
	void cabemTresEAQuartaDizQuantoFalta() {
		assertThat(janela.ocupar("a", MEIO_DIA)).isEmpty();
		assertThat(janela.ocupar("a", MEIO_DIA.plusSeconds(600))).isEmpty();
		assertThat(janela.ocupar("a", MEIO_DIA.plusSeconds(1200))).isEmpty();

		// A primeira, das 12h00, só sai da janela às 13h00.
		assertThat(janela.ocupar("a", MEIO_DIA.plusSeconds(1800))).contains(Duration.ofMinutes(30));
	}

	@Test
	void asVagasAbremUmaAUmaENaoTodasNaViradaDaHora() {
		for (int minuto = 0; minuto < 30; minuto += 10) {
			janela.ocupar("a", MEIO_DIA.plusSeconds(minuto * 60));
		}
		Instant umaHoraDepois = MEIO_DIA.plus(Duration.ofHours(1));

		assertThat(janela.ocupar("a", umaHoraDepois)).isEmpty(); // a das 12h00 saiu
		assertThat(janela.ocupar("a", umaHoraDepois)).contains(Duration.ofMinutes(10)); // a das 12h10, ainda não
	}

	@Test
	void umaOrigemNaoGastaAVagaDaOutra() {
		for (int i = 0; i < 4; i++) {
			janela.ocupar("a", MEIO_DIA);
		}
		assertThat(janela.ocupar("b", MEIO_DIA)).isEmpty();
	}

	@Test
	void vagaDevolvidaPodeSerUsadaDeNovo() {
		for (int i = 0; i < 10; i++) {
			assertThat(janela.ocupar("a", MEIO_DIA)).isEmpty();
			janela.desocupar("a", MEIO_DIA);
		}
		assertThat(janela.origensGuardadas()).isZero();
	}

	@Test
	void cemAoMesmoTempoSoTresPassam() throws Exception {
		List<Optional<Duration>> respostas = Concorrencia.dispararAoMesmoTempo(100, i -> janela.ocupar("a", MEIO_DIA));

		assertThat(respostas).filteredOn(Optional::isEmpty).hasSize(3);
	}

	@Test
	void esqueceAsOrigensAntigasParaNaoEncherAMemoria() {
		for (int i = 0; i < 10_000; i++) {
			janela.ocupar("origem-" + i, MEIO_DIA);
		}
		janela.ocupar("nova", MEIO_DIA.plus(Duration.ofHours(2)));

		assertThat(janela.origensGuardadas()).isEqualTo(1);
	}

}

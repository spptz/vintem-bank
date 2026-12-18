package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import br.com.vintembank.exception.RequisicaoInvalidaException;

class PeriodoDoExtratoTest {

	private static final LocalDate HOJE = LocalDate.parse("2026-12-18");
	private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

	@Test
	void semDatasSaoOsUltimos30DiasContandoHoje() {
		PeriodoDoExtrato periodo = PeriodoDoExtrato.resolver(null, null, HOJE);

		assertThat(periodo.inicio()).isEqualTo("2026-11-19");
		assertThat(periodo.fim()).isEqualTo(HOJE);
	}

	@Test
	void soComInicioOFimEhHoje() {
		assertThat(PeriodoDoExtrato.resolver(LocalDate.parse("2026-12-01"), null, HOJE).fim()).isEqualTo(HOJE);
	}

	@Test
	void soComFimOInicioEh29DiasAntes() {
		assertThat(PeriodoDoExtrato.resolver(null, LocalDate.parse("2026-10-31"), HOJE).inicio())
				.isEqualTo("2026-10-02");
	}

	@Test
	void umDiaSoEhValido() {
		assertThat(PeriodoDoExtrato.resolver(HOJE, HOJE, HOJE)).isEqualTo(new PeriodoDoExtrato(HOJE, HOJE));
	}

	@Test
	void inicioDepoisDoFimEhRecusado() {
		assertThatThrownBy(() -> PeriodoDoExtrato.resolver(HOJE, HOJE.minusDays(1), HOJE))
				.isInstanceOf(RequisicaoInvalidaException.class)
				.hasMessage("A data inicial não pode ser depois da final.");
	}

	@Test
	void exatamenteUmAnoPassaUmDiaAMaisNao() {
		assertThat(PeriodoDoExtrato.resolver(LocalDate.parse("2025-12-18"), HOJE, HOJE)).isNotNull();

		assertThatThrownBy(() -> PeriodoDoExtrato.resolver(LocalDate.parse("2025-12-17"), HOJE, HOJE))
				.isInstanceOf(RequisicaoInvalidaException.class)
				.hasMessage("O período máximo é de 1 ano por consulta.");
	}

	@Test
	void convertePara00hEmBrasiliaComFimExclusivoNoDiaSeguinte() {
		PeriodoDoExtrato periodo = new PeriodoDoExtrato(HOJE, HOJE);

		// Brasília é UTC−3: 00:00 em Brasília = 03:00 em UTC.
		assertThat(periodo.inicioEm(BRASILIA)).isEqualTo(Instant.parse("2026-12-18T03:00:00Z"));
		assertThat(periodo.fimExclusivoEm(BRASILIA)).isEqualTo(Instant.parse("2026-12-19T03:00:00Z"));
	}

}

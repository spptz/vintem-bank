package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;

import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.service.PeriodoDoResumo.Trecho;

class PeriodoDoResumoTest {

	private static final LocalDate HOJE = LocalDate.of(2026, 12, 20);
	private static final YearMonth CONTA_ANTIGA = YearMonth.of(2024, 1);

	@Test
	void semNadaValeOMesAtual() {
		PeriodoDoResumo periodo = PeriodoDoResumo.resolver(null, null, HOJE);

		assertThat(periodo.inteiro()).isEqualTo(new Trecho(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
		assertThat(periodo.anterior()).isEqualTo(new Trecho(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
	}

	@Test
	void oAnteriorDeUmAnoEOAnoInteiroAntesDele() {
		assertThat(doAno(2026).anterior())
				.isEqualTo(new Trecho(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)));
	}

	@Test
	void aJanelaDeSeisMesesNaoAndaAoEscolherUmMesDentroDela() {
		for (int mes = 7; mes <= 12; mes++) {
			assertThat(doMes(2026, mes).mesesDoGrafico(CONTA_ANTIGA))
					.hasSize(6).startsWith(YearMonth.of(2026, 7)).endsWith(YearMonth.of(2026, 12));
		}
		// Junho já é da janela anterior.
		assertThat(doMes(2026, 6).mesesDoGrafico(CONTA_ANTIGA))
				.hasSize(6).startsWith(YearMonth.of(2026, 1)).endsWith(YearMonth.of(2026, 6));
	}

	@Test
	void oGraficoDoAnoVaiDoPrimeiroMovimentoAteOMesAtual() {
		assertThat(doAno(2026).mesesDoGrafico(YearMonth.of(2026, 11)))
				.containsExactly(YearMonth.of(2026, 11), YearMonth.of(2026, 12));
		assertThat(doAno(2025).mesesDoGrafico(CONTA_ANTIGA)).hasSize(12);
		assertThat(doAno(2023).mesesDoGrafico(CONTA_ANTIGA)).isEmpty();
	}

	@Test
	void oSaldoVaiDoPrimeiroMovimentoAteHoje() {
		assertThat(doMes(2026, 12).pontosDoSaldo(LocalDate.of(2026, 12, 18))).extracting(Trecho::fim)
				.containsExactly(LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 19), HOJE);
		assertThat(doMes(2026, 11).pontosDoSaldo(CONTA_ANTIGA.atDay(1))).hasSize(30);
		// No ano, um ponto por mês; o do mês que ainda não acabou é hoje.
		assertThat(doAno(2026).pontosDoSaldo(LocalDate.of(2026, 10, 5))).extracting(Trecho::fim)
				.containsExactly(LocalDate.of(2026, 10, 31), LocalDate.of(2026, 11, 30), HOJE);
	}

	@Test
	void recusaOFuturoAnosAbsurdosEOsDoisJuntos() {
		assertThatThrownBy(() -> doMes(2027, 1)).isInstanceOf(RequisicaoInvalidaException.class);
		assertThatThrownBy(() -> doMes(1999, 12)).isInstanceOf(RequisicaoInvalidaException.class);
		assertThatThrownBy(() -> doAno(2027)).isInstanceOf(RequisicaoInvalidaException.class);
		assertThatThrownBy(() -> doAno(-5)).isInstanceOf(RequisicaoInvalidaException.class);
		YearMonth janeiro = YearMonth.of(2026, 1);
		assertThatThrownBy(() -> PeriodoDoResumo.resolver(janeiro, 2026, HOJE))
				.isInstanceOf(RequisicaoInvalidaException.class);
	}

	private static PeriodoDoResumo doMes(int ano, int mes) {
		return PeriodoDoResumo.resolver(YearMonth.of(ano, mes), null, HOJE);
	}

	private static PeriodoDoResumo doAno(int ano) {
		return PeriodoDoResumo.resolver(null, ano, HOJE);
	}

}

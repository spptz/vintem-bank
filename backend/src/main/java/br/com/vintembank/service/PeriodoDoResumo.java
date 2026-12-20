package br.com.vintembank.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.com.vintembank.exception.RequisicaoInvalidaException;

/**
 * O período de um resumo: um mês ou um ano inteiro, sempre em dias do calendário de Brasília.
 * Aqui só há contas de calendário, sem banco nem fuso, o que deixa as regras fáceis de testar.
 *
 * @param hoje o dia de hoje em Brasília: nada depois dele aparece nos gráficos
 */
record PeriodoDoResumo(YearMonth primeiro, YearMonth ultimo, LocalDate hoje) {

	/** Quantos meses o gráfico mostra quando se pede um mês só. */
	static final int MESES_NO_GRAFICO = 6;

	/** Bem antes de existir qualquer conta; barra anos absurdos na URL. */
	private static final int ANO_MINIMO = 2000;

	/** Um trecho de dias, com os dois incluídos. */
	record Trecho(LocalDate inicio, LocalDate fim) {

		static Trecho de(YearMonth mes) {
			return new Trecho(mes.atDay(1), mes.atEndOfMonth());
		}

	}

	/** Sem mês nem ano, vale o mês atual. */
	static PeriodoDoResumo resolver(YearMonth mes, Integer ano, LocalDate hoje) {
		if (mes != null && ano != null) {
			throw new RequisicaoInvalidaException("Informe o mês ou o ano, não os dois.");
		}
		YearMonth atual = YearMonth.from(hoje);
		YearMonth primeiro = ano != null && ano >= ANO_MINIMO && ano <= hoje.getYear() ? YearMonth.of(ano, 1)
				: mes != null ? mes : atual;
		boolean anoInvalido = ano != null && primeiro.getYear() != ano;
		if (anoInvalido || primeiro.getYear() < ANO_MINIMO || primeiro.isAfter(atual)) {
			throw new RequisicaoInvalidaException("Escolha um período até o mês atual.");
		}
		return new PeriodoDoResumo(primeiro, ano != null ? primeiro.withMonth(12) : primeiro, hoje);
	}

	boolean anual() {
		return !primeiro.equals(ultimo);
	}

	Trecho inteiro() {
		return new Trecho(primeiro.atDay(1), ultimo.atEndOfMonth());
	}

	/** O mês ou o ano logo antes deste. */
	Trecho anterior() {
		return new Trecho(primeiro.minusMonths(anual() ? 12 : 1).atDay(1), primeiro.atDay(1).minusDays(1));
	}

	/**
	 * Os meses do gráfico de colunas. Num ano, os dele. Num mês, uma janela de seis que o contém.
	 *
	 * As janelas são fixas, contadas para trás a partir do mês atual. Se a janela terminasse sempre no mês
	 * escolhido, clicar numa coluna faria o gráfico inteiro andar debaixo do dedo de quem clicou.
	 *
	 * @param primeiroMes o do primeiro movimento da conta: meses antes dele não entram
	 */
	List<YearMonth> mesesDoGrafico(YearMonth primeiroMes) {
		YearMonth atual = YearMonth.from(hoje);
		YearMonth inicio = primeiro;
		YearMonth fim = ultimo;
		if (!anual()) {
			long janelasAtras = primeiro.until(atual, ChronoUnit.MONTHS) / MESES_NO_GRAFICO;
			fim = atual.minusMonths(janelasAtras * MESES_NO_GRAFICO);
			inicio = fim.minusMonths(MESES_NO_GRAFICO - 1);
		}
		YearMonth de = inicio.isBefore(primeiroMes) ? primeiroMes : inicio;
		YearMonth ate = fim.isAfter(atual) ? atual : fim;
		if (de.isAfter(ate)) {
			return List.of(); // pediu um período de antes do primeiro movimento
		}
		return IntStream.rangeClosed(0, (int) de.until(ate, ChronoUnit.MONTHS)).mapToObj(de::plusMonths).toList();
	}

	/** Os pontos da linha do saldo: cada dia do mês, ou cada mês do ano, do primeiro movimento até hoje. */
	List<Trecho> pontosDoSaldo(LocalDate primeiroMovimento) {
		Stream<Trecho> todos = anual()
				? IntStream.range(0, 12).mapToObj(primeiro::plusMonths).map(Trecho::de)
				: primeiro.atDay(1).datesUntil(primeiro.plusMonths(1).atDay(1)).map(dia -> new Trecho(dia, dia));
		return todos
				.filter(t -> !t.inicio().isAfter(hoje) && !t.fim().isBefore(primeiroMovimento))
				// O mês atual ainda não acabou: o ponto dele é hoje.
				.map(t -> t.fim().isAfter(hoje) ? new Trecho(t.inicio(), hoje) : t)
				.toList();
	}

}

package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import br.com.vintembank.entity.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;

/** Tudo o que a tela de resumo mostra, calculado no mesmo instante: as partes sempre somam o total. */
public record ResumoResponse(
		@Schema(description = "Primeiro dia do período", example = "2026-12-01") LocalDate inicio,
		@Schema(description = "Último dia do período", example = "2026-12-31") LocalDate fim,
		@Schema(type = "string", example = "2026-07",
				description = "O mês do primeiro movimento da conta: antes dele não há o que consultar")
		YearMonth primeiroMes,
		@Schema(description = "Depósitos e transferências recebidas", example = "2500.00") BigDecimal entrou,
		@Schema(description = "Transferências enviadas", example = "830.50") BigDecimal saiu,
		@Schema(description = "O mês ou o ano anterior; nulo se a conta ainda não tinha movimento") Anterior anterior,
		@Schema(description = "Os meses do gráfico: os do ano pedido, ou seis meses que incluem o mês pedido. "
				+ "Começa no primeiro mês com movimento, então uma conta nova não recebe meses zerados")
		List<Mes> meses,
		@Schema(description = "O que saiu, por categoria, da maior soma para a menor") List<PorCategoria> categorias,
		Destinos destinos,
		@Schema(description = "Saldo no fim de cada dia do mês pedido, ou de cada mês do ano pedido, até hoje")
		List<Saldo> saldos) {

	public record Anterior(BigDecimal entrou, BigDecimal saiu) {
	}

	public record Mes(
			@Schema(type = "string", example = "2026-12") YearMonth mes,
			@Schema(example = "2500.00") BigDecimal entrou,
			@Schema(example = "830.50") BigDecimal saiu) {
	}

	public record PorCategoria(
			Categoria categoria,
			@Schema(example = "350.00") BigDecimal total,
			@Schema(description = "Quantas transferências", example = "3") long quantidade) {
	}

	public record Destinos(
			@Schema(description = "As 5 pessoas com as maiores somas, da maior para a menor") List<Destino> maiores,
			@Schema(description = "Todas as demais juntas; nulo se não houver") Outros outros) {
	}

	public record Destino(
			@Schema(example = "Maria da Silva") String nome,
			@Schema(example = "482913-1") String conta,
			@Schema(example = "350.00") BigDecimal total,
			@Schema(description = "Quantas transferências", example = "3") long quantidade) {
	}

	public record Outros(
			@Schema(description = "Quantas pessoas", example = "4") long pessoas,
			@Schema(example = "120.00") BigDecimal total,
			@Schema(description = "Quantas transferências", example = "6") long quantidade) {
	}

	public record Saldo(
			@Schema(description = "O dia, ou o último dia do mês", example = "2026-12-18") LocalDate dia,
			@Schema(example = "1669.50") BigDecimal saldo) {
	}

}

package br.com.vintembank.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import br.com.vintembank.exception.RequisicaoInvalidaException;

/**
 * O período de um extrato, em dias do calendário de quem usa o banco (ex.: de 01/12 a 18/12).
 *
 * O banco de dados guarda tudo em UTC. Para consultar, o período vira um intervalo "semiaberto":
 *   início = 00:00 do primeiro dia, no fuso do usuário   (incluído)
 *   fim    = 00:00 do dia SEGUINTE ao último             (excluído)
 * e a consulta usa  data_hora >= início AND data_hora < fim.
 *
 * Por que não "até 23:59:59"? Porque um lançamento às 23:59:59,5 ficaria de fora.
 * Com o fim excluído no dia seguinte, não existe brecha nenhuma.
 */
public record PeriodoDoExtrato(LocalDate inicio, LocalDate fim) {

	/** Sem datas, o extrato mostra os últimos 30 dias (hoje incluído). */
	static final int DIAS_PADRAO = 30;

	/**
	 * Monta o período a partir do que veio na requisição (cada data pode faltar) e valida.
	 *
	 * @param hoje o dia de hoje no fuso do usuário
	 */
	public static PeriodoDoExtrato resolver(LocalDate inicioPedido, LocalDate fimPedido, LocalDate hoje) {
		LocalDate fim = fimPedido != null ? fimPedido : hoje;
		LocalDate inicio = inicioPedido != null ? inicioPedido : fim.minusDays(DIAS_PADRAO - 1);

		if (inicio.isAfter(fim)) {
			throw new RequisicaoInvalidaException("A data inicial não pode ser depois da final.");
		}
		if (fim.isAfter(inicio.plusYears(1))) {
			throw new RequisicaoInvalidaException("O período máximo é de 1 ano por consulta.");
		}
		return new PeriodoDoExtrato(inicio, fim);
	}

	/** 00:00 do primeiro dia, no fuso do usuário, convertido para um instante (UTC). Incluído. */
	public Instant inicioEm(ZoneId fuso) {
		return inicio.atStartOfDay(fuso).toInstant();
	}

	/** 00:00 do dia seguinte ao último, no fuso do usuário. Excluído. */
	public Instant fimExclusivoEm(ZoneId fuso) {
		return fim.plusDays(1).atStartOfDay(fuso).toInstant();
	}

}

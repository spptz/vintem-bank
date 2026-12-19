package br.com.vintembank.service;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

/**
 * O período noturno (por padrão, das 20h às 6h no horário de Brasília), que atravessa a meia-noite.
 *
 * A pergunta que esta classe responde é: "agora é noite? Se for, quando esta noite começou?".
 * Com o início da noite, o service soma tudo que a conta já transferiu desde então.
 *
 * Exemplos com a janela 20h–6h:
 * - 23h do dia 18  → noite, começou às 20h do dia 18
 * - 2h do dia 19   → noite, começou às 20h do dia 18 (ontem)
 * - 14h do dia 19  → dia, que começou às 6h
 *
 * O fuso importa: o servidor pode estar em UTC, mas "20h" é 20h em Brasília.
 */
public record JanelaNoturna(int horaDeInicio, int horaDeFim, ZoneId fusoHorario) {

	public JanelaNoturna {
		if (horaDeInicio <= horaDeFim) {
			throw new IllegalArgumentException("A noite precisa atravessar a meia-noite (ex.: das 20h às 6h).");
		}
	}

	/** O momento em que a noite atual começou, ou vazio se agora é dia. */
	public Optional<Instant> inicioDaNoiteAtual(Instant agora) {
		ZonedDateTime local = agora.atZone(fusoHorario);
		LocalTime hora = local.toLocalTime();
		LocalTime inicio = LocalTime.of(horaDeInicio, 0);
		LocalTime fim = LocalTime.of(horaDeFim, 0);

		if (!hora.isBefore(inicio)) { // de 20h até meia-noite: a noite começou hoje
			return Optional.of(local.toLocalDate().atTime(inicio).atZone(fusoHorario).toInstant());
		}
		if (hora.isBefore(fim)) { // da meia-noite até 6h: a noite começou ontem
			return Optional.of(local.toLocalDate().minusDays(1).atTime(inicio).atZone(fusoHorario).toInstant());
		}
		return Optional.empty();
	}

	/** Quando o dia atual começou (às 6h). Só faz sentido de dia: use depois de inicioDaNoiteAtual dar vazio. */
	public Instant inicioDoDiaAtual(Instant agora) {
		return agora.atZone(fusoHorario).toLocalDate().atTime(horaDeFim, 0).atZone(fusoHorario).toInstant();
	}

}

package br.com.vintembank.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Conta quantas vezes cada origem (um endereço de internet) fez algo nos últimos X minutos.
 *
 * É uma "janela deslizante": guarda o horário de cada ocorrência e ignora as que já saíram do período.
 * Um contador que zera de hora em hora deixaria passar o dobro na virada: 5 às 13h59 e mais 5 às 14h.
 *
 * Fica na memória, o que basta para uma API só. Com várias cópias da API, cada uma contaria separado,
 * e o lugar certo seria um armazenamento comum, como o Redis.
 */
class JanelaPorOrigem {

	/** A partir deste tamanho, aproveita uma chamada para esquecer as origens que não contam mais. */
	private static final int LIMPAR_A_PARTIR_DE = 10_000;

	private final int maximo;
	private final Duration periodo;
	private final ConcurrentMap<String, Deque<Instant>> ocorrencias = new ConcurrentHashMap<>();

	JanelaPorOrigem(int maximo, Duration periodo) {
		this.maximo = maximo;
		this.periodo = periodo;
	}

	/**
	 * Registra uma ocorrência, se ainda houver vaga.
	 *
	 * O compute do ConcurrentHashMap trava só aquela origem: duas requisições simultâneas
	 * do mesmo endereço não conseguem ocupar juntas a última vaga.
	 *
	 * @return vazio se coube; senão, quanto falta para abrir uma vaga
	 */
	Optional<Duration> ocupar(String origem, Instant agora) {
		if (ocorrencias.size() >= LIMPAR_A_PARTIR_DE) {
			ocorrencias.keySet().forEach(chave -> descartarAntigas(chave, agora));
		}
		Duration[] espera = new Duration[1];
		ocorrencias.compute(origem, (chave, horarios) -> {
			Deque<Instant> recentes = horarios == null ? new ArrayDeque<>() : semAntigas(horarios, agora);
			if (recentes.size() >= maximo) {
				espera[0] = Duration.between(agora, recentes.peekFirst().plus(periodo));
			} else {
				recentes.addLast(agora);
			}
			return recentes;
		});
		return Optional.ofNullable(espera[0]);
	}

	/** Devolve uma vaga ocupada naquele instante, porque a ocorrência não deve contar. */
	void desocupar(String origem, Instant quando) {
		ocorrencias.computeIfPresent(origem, (chave, horarios) -> {
			horarios.removeLastOccurrence(quando);
			return horarios.isEmpty() ? null : horarios;
		});
	}

	int origensGuardadas() {
		return ocorrencias.size();
	}

	private void descartarAntigas(String origem, Instant agora) {
		ocorrencias.computeIfPresent(origem,
				(chave, horarios) -> semAntigas(horarios, agora).isEmpty() ? null : horarios);
	}

	private Deque<Instant> semAntigas(Deque<Instant> horarios, Instant agora) {
		Instant corte = agora.minus(periodo);
		horarios.removeIf(horario -> !horario.isAfter(corte));
		return horarios;
	}

}

package br.com.vintembank.service;

import java.time.Clock;
import java.time.Instant;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import br.com.vintembank.config.LimiteDeConsultasProperties;
import br.com.vintembank.exception.MuitasRequisicoesException;
import br.com.vintembank.exception.RecursoNaoEncontradoException;

/**
 * Impede que alguém use a busca de destinatário para descobrir quem tem conta.
 *
 * A busca mostra o nome do dono, o que é necessário para conferir antes de enviar. Mas um robô poderia
 * testar milhares de e-mails e telefones e montar uma lista de nomes. Como quase tudo que ele testa não
 * existe, limitar as buscas sem resultado o para, e quem usa normalmente nem percebe.
 */
@Component
public class LimiteDeConsultas {

	private final JanelaPorOrigem semResultado;
	private final Clock relogio;

	public LimiteDeConsultas(LimiteDeConsultasProperties regras, Clock relogio) {
		this.semResultado = new JanelaPorOrigem(regras.maximo(), regras.periodo());
		this.relogio = relogio;
	}

	/** Faz a busca, se a pessoa ainda puder. Só conta se a busca terminar em "não encontrado". */
	public <T> T buscar(Long usuarioId, Supplier<T> busca) {
		String quem = usuarioId.toString();
		Instant agora = relogio.instant();
		semResultado.ocupar(quem, agora).ifPresent(espera -> {
			throw new MuitasRequisicoesException("Muitas buscas sem resultado", espera);
		});
		try {
			T resultado = busca.get();
			semResultado.desocupar(quem, agora);
			return resultado;
		} catch (RecursoNaoEncontradoException e) {
			throw e; // a vaga continua ocupada
		} catch (RuntimeException e) {
			semResultado.desocupar(quem, agora);
			throw e;
		}
	}

}

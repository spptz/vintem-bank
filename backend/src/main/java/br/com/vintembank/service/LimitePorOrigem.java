package br.com.vintembank.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import br.com.vintembank.config.LimitePorOrigemProperties;
import br.com.vintembank.exception.MuitasRequisicoesException;

/**
 * Freia robôs: limita quantas contas e quantos erros podem vir do mesmo endereço de internet.
 *
 * Complementa o limite por usuário (TentativasDeSenha). Aquele protege uma conta contra muitas senhas;
 * este, muitas contas contra uma mesma pessoa, que poderia testar uma senha comum em cada uma delas.
 *
 * Só o que dá errado conta como falha, e só conta criada conta como cadastro. Numa faculdade, todos
 * saem para a internet pelo mesmo endereço, e quem usa o site normalmente não deve pagar pelos outros.
 *
 * A vaga é ocupada antes e devolvida depois, se for o caso. Conferir antes e contar só no fim deixaria
 * cem requisições simultâneas passarem todas pela conferência antes de a primeira ser contada.
 */
@Component
public class LimitePorOrigem {

	private static final Logger log = LoggerFactory.getLogger(LimitePorOrigem.class);

	private final JanelaPorOrigem falhas;
	private final JanelaPorOrigem cadastros;
	private final Clock relogio;

	public LimitePorOrigem(LimitePorOrigemProperties regras, Clock relogio) {
		this.falhas = new JanelaPorOrigem(regras.falhas().maximo(), regras.falhas().periodo());
		this.cadastros = new JanelaPorOrigem(regras.cadastros().maximo(), regras.cadastros().periodo());
		this.relogio = relogio;
	}

	/** As vagas de uma requisição em andamento. */
	public record Vaga(String origem, Instant quando, boolean cadastro) {
	}

	/** Chame antes de atender a requisição. Lança MuitasRequisicoesException se não houver vaga. */
	public Vaga ocupar(String origem, boolean cadastro) {
		Instant agora = relogio.instant();
		exigir(falhas.ocupar(origem, agora), "Muitas tentativas a partir desta rede");
		if (cadastro) {
			Optional<Duration> espera = cadastros.ocupar(origem, agora);
			if (espera.isPresent()) {
				falhas.desocupar(origem, agora);
				exigir(espera, "Muitas contas criadas a partir desta rede");
			}
		}
		return new Vaga(origem, agora, cadastro);
	}

	/** Chame no fim. Deu certo: não é falha. Deu errado: nenhuma conta foi criada. */
	public void concluir(Vaga vaga, boolean deuCerto) {
		if (deuCerto) {
			falhas.desocupar(vaga.origem(), vaga.quando());
		} else if (vaga.cadastro()) {
			cadastros.desocupar(vaga.origem(), vaga.quando());
		}
	}

	private static void exigir(Optional<Duration> espera, String motivo) {
		espera.ifPresent(tempo -> {
			log.warn("Limite por origem atingido: {}", motivo); // sem o endereço, que é dado pessoal
			throw new MuitasRequisicoesException(motivo, tempo);
		});
	}

}

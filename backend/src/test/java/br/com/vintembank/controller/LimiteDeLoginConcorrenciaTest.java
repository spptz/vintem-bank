package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrar;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Um atacante dispara muitas senhas ao mesmo tempo, esperando que todas passem pela checagem
 * "está bloqueado?" antes de qualquer erro ser contado.
 *
 * Este teste NÃO é @Transactional: cada requisição precisa da própria transação, como em produção.
 * Por isso, o que ele cria é apagado à mão no fim.
 */
@TesteDeIntegracao
class LimiteDeLoginConcorrenciaTest {

	private static final String EMAIL = "concorrencia@exemplo.com";
	private static final int TENTATIVAS_SIMULTANEAS = 20;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void apagarUsuarioDeTeste() {
		jdbc.update("DELETE c FROM conta c JOIN usuario u ON u.id = c.usuario_id WHERE u.email = ?", EMAIL);
		jdbc.update("DELETE FROM usuario WHERE email = ?", EMAIL);
	}

	@Test
	void vinteSenhasErradasAoMesmoTempoSoTestamQuatro() throws Exception {
		cadastrar(mvc, "Alvo", CpfsDeTeste.gerar(200), EMAIL, "senhaForte123").andExpect(status().isCreated());

		List<Integer> respostas = dispararAoMesmoTempo(TENTATIVAS_SIMULTANEAS,
				() -> login(mvc, EMAIL, "chute123").andReturn().getResponse().getStatus());

		// Com a linha travada, as tentativas passam uma de cada vez:
		// 4 erram (401), a 5ª erra e bloqueia (429), e as outras 15 já encontram o bloqueio (429).
		// Sem a trava, várias leriam "0 falhas" ao mesmo tempo, e bem mais de 4 senhas seriam testadas.
		assertThat(respostas).filteredOn(status -> status == 401).hasSize(4);
		assertThat(respostas).filteredOn(status -> status == 429).hasSize(TENTATIVAS_SIMULTANEAS - 4);

		login(mvc, EMAIL, "senhaForte123").andExpect(status().isTooManyRequests());
	}

	/** Prepara todas as threads e solta todas juntas, para as requisições chegarem ao mesmo tempo. */
	private static List<Integer> dispararAoMesmoTempo(int quantidade, Tarefa tarefa) throws Exception {
		CountDownLatch largada = new CountDownLatch(1);
		try (ExecutorService threads = Executors.newFixedThreadPool(quantidade)) {
			List<Future<Integer>> futuros = new ArrayList<>();
			for (int i = 0; i < quantidade; i++) {
				futuros.add(threads.submit(() -> {
					largada.await();
					return tarefa.executar();
				}));
			}
			largada.countDown();

			List<Integer> resultados = new ArrayList<>();
			for (Future<Integer> futuro : futuros) {
				resultados.add(futuro.get());
			}
			return resultados;
		}
	}

	@FunctionalInterface
	private interface Tarefa {
		Integer executar() throws Exception;
	}

}

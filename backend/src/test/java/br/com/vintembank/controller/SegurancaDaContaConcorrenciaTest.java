package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.alterarSenha;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.cookieDeSessao;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.encerrarOutrasSessoes;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static br.com.vintembank.RequisicoesDeTeste.renovar;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.vintembank.Concorrencia;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Operações de segurança disputando com outras no mesmo instante. Alguns testes se repetem,
 * porque a ordem em que as threads chegam muda a cada execução.
 * Não é @Transactional: cada requisição tem a própria transação, como em produção.
 */
@TesteDeIntegracao
class SegurancaDaContaConcorrenciaTest {

	private static final String EMAIL = "concorrencia-seguranca@exemplo.com";
	private static final String SENHA = "senhaForte123";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private TransactionTemplate transacao;

	private Sessao maria;

	@BeforeEach
	void cadastrar() throws Exception {
		maria = cadastrarELogar(mvc, "Maria", CpfsDeTeste.gerar(1320), EMAIL);
	}

	@AfterEach
	void limpar() {
		LimpezaDeTeste.apagarUsuario(jdbc, EMAIL);
	}

	/**
	 * Oito aparelhos renovam a sessão enquanto a Maria manda sair de todos os outros.
	 * Nada pode travar (um deadlock viraria erro), e nenhuma sessão pode escapar.
	 */
	@RepeatedTest(5)
	void sairDosOutrosEnquantoElesRenovamNaoTravaENinguemEscapa() throws Exception {
		String esteAparelho = cookieDeSessao(login(mvc, EMAIL, SENHA));
		List<String> outros = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			outros.add(cookieDeSessao(login(mvc, EMAIL, SENHA)));
		}

		List<ResultActions> respostas = Concorrencia.dispararAoMesmoTempo(10,
				i -> i < 8 ? renovar(mvc, outros.get(i)) : encerrarOutrasSessoes(mvc, maria, esteAparelho));
		List<ResultActions> renovacoes = respostas.subList(0, 8);
		List<ResultActions> saidas = respostas.subList(8, 10);

		assertThat(renovacoes).allSatisfy(r -> assertThat(codigo(r)).isIn(200, 401));
		assertThat(saidas).allSatisfy(r -> assertThat(codigo(r)).isEqualTo(204));

		// Quem conseguiu renovar antes recebeu um token novo, e ele também precisa ter sido revogado.
		for (ResultActions renovacao : renovacoes) {
			String novo = cookieDeSessao(renovacao);
			if (novo != null) {
				renovar(mvc, novo).andExpect(status().isUnauthorized());
			}
		}
		renovar(mvc, esteAparelho).andExpect(status().isOk());
	}

	/** Sem a trava no perfil, salvar o nome regravaria a linha inteira, com a senha antiga de volta. */
	@RepeatedTest(5)
	void alterarONomeEASenhaJuntosNaoPerdeNenhumDosDois() throws Exception {
		List<Integer> codigos = Concorrencia.dispararAoMesmoTempo(6, i -> codigo(i == 0
				? alterarSenha(mvc, maria, null, SENHA, "outraSenha456")
				: chamar(mvc, HttpMethod.PATCH, "/perfil", maria, null, "{ \"nome\": \"Maria Nova " + i + "\" }")));

		assertThat(codigos).containsExactly(204, 200, 200, 200, 200, 200);
		login(mvc, EMAIL, "outraSenha456").andExpect(status().isOk());
		assertThat(jdbc.queryForObject("SELECT nome FROM usuario WHERE email = ?", String.class, EMAIL))
				.startsWith("Maria Nova");
	}

	/**
	 * O pedido de encerrar chega quando um depósito já travou a conta, mas ainda não confirmou.
	 * Quem encerra precisa esperar e ver o saldo novo. Se lesse o saldo antigo (zero), a conta seria
	 * encerrada e os R$ 10,00 sumiriam.
	 *
	 * Disparar os dois juntos não serve aqui: conferir a senha (BCrypt) demora tanto que o depósito sempre
	 * termina antes. Por isso o teste faz o papel do depósito e segura a trava pelo tempo necessário.
	 */
	@Test
	void encerrarDuranteUmDepositoEsperaEVeOSaldoNovo() throws Exception {
		try (ExecutorService thread = Executors.newSingleThreadExecutor()) {
			Future<Integer> encerramento = transacao.execute(tx -> {
				jdbc.queryForList("SELECT id FROM conta WHERE usuario_id = ? FOR UPDATE", maria.usuarioId());
				Future<Integer> pedido = thread.submit(() -> codigo(encerrarConta(mvc, maria, SENHA)));
				esperar(Duration.ofSeconds(1)); // tempo de sobra para o pedido conferir a senha e chegar à conta
				assertThat(pedido.isDone()).as("o encerramento espera o depósito").isFalse();
				jdbc.update("UPDATE conta SET saldo = 10.00 WHERE usuario_id = ?", maria.usuarioId());
				return pedido;
			}); // aqui o "depósito" confirma e solta a trava

			assertThat(encerramento.get()).isEqualTo(422);
		}
		Map<String, Object> conta = jdbc.queryForMap("SELECT status, saldo FROM conta WHERE usuario_id = ?",
				maria.usuarioId());
		assertThat(conta.get("status")).isEqualTo("ATIVA");
		assertThat((BigDecimal) conta.get("saldo")).isEqualByComparingTo("10.00");
	}

	private static void esperar(Duration tempo) {
		try {
			Thread.sleep(tempo);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}

	private static int codigo(ResultActions resposta) {
		return resposta.andReturn().getResponse().getStatus();
	}

}

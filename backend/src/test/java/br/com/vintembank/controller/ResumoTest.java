package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/** Os números e os gráficos de um mês ou de um ano. */
@TesteDeIntegracao
@Transactional
class ResumoTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;
	private int operacao;

	@BeforeEach
	void prepararContas() throws Exception {
		em("2026-07-10T12:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1600), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1601), "joao@exemplo.com");
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@Test
	void semTokenNaoResponde() throws Exception {
		chamar(mvc, GET, "/resumo", null, null, null).andExpect(status().isUnauthorized());
	}

	// ---------- por mês ----------

	@Test
	void somaOQueEntrouEOQueSaiuEmCadaMes() throws Exception {
		em("2026-10-05T12:00");
		deposito(maria, "1000.00");
		enviar(maria, joao, "200.00");
		enviar(maria, joao, "50.50");
		em("2026-12-20T12:00");
		enviar(joao, maria, "30.00");

		// Começa em outubro, o primeiro mês com movimento; novembro, no meio, aparece zerado.
		resumo(maria, "")
				.andExpect(jsonPath("$.inicio").value("2026-12-01"))
				.andExpect(jsonPath("$.fim").value("2026-12-31"))
				.andExpect(jsonPath("$.primeiroMes").value("2026-10"))
				.andExpect(jsonPath("$.entrou").value(30.00))
				.andExpect(jsonPath("$.saiu").value(0.00))
				.andExpect(jsonPath("$.anterior.entrou").value(0.00))
				.andExpect(jsonPath("$.meses[*].mes").value(contains("2026-10", "2026-11", "2026-12")))
				.andExpect(jsonPath("$.meses[*].entrou").value(contains(1000.00, 0.00, 30.00)))
				.andExpect(jsonPath("$.meses[*].saiu").value(contains(250.50, 0.00, 0.00)));
		resumo(maria, "?mes=2026-11")
				.andExpect(jsonPath("$.anterior.entrou").value(1000.00))
				.andExpect(jsonPath("$.anterior.saiu").value(250.50));
		// Antes de outubro a conta não tinha movimento: não há com o que comparar.
		resumo(maria, "?mes=2026-10").andExpect(jsonPath("$.anterior").isEmpty());
	}

	/** 22h do dia 31 em Brasília já é dia 1º em UTC, que é como o banco guarda. */
	@Test
	void aViradaDoMesSegueOHorarioDeBrasilia() throws Exception {
		em("2026-10-31T22:00");
		deposito(maria, "100.00");
		enviar(maria, joao, "40.00");
		em("2026-11-01T00:00");
		deposito(maria, "7.00");

		resumo(maria, "")
				.andExpect(jsonPath("$.meses[*].mes").value(contains("2026-10", "2026-11")))
				.andExpect(jsonPath("$.meses[*].entrou").value(contains(100.00, 7.00)));
		resumo(maria, "?mes=2026-10")
				.andExpect(jsonPath("$.saiu").value(40.00))
				.andExpect(jsonPath("$.categorias[*].total").value(contains(40.00)))
				.andExpect(jsonPath("$.destinos.maiores[*].total").value(contains(40.00)));
	}

	@Test
	void oAnoSomaOsMesesDele() throws Exception {
		em("2026-11-10T12:00");
		deposito(maria, "500.00");
		em("2026-12-31T23:30");
		enviar(maria, joao, "80.00");
		em("2027-01-01T00:30");
		enviar(maria, joao, "5.00");

		resumo(maria, "?ano=2026")
				.andExpect(jsonPath("$.entrou").value(500.00))
				.andExpect(jsonPath("$.saiu").value(80.00))
				.andExpect(jsonPath("$.anterior").isEmpty())
				.andExpect(jsonPath("$.meses[*].mes").value(contains("2026-11", "2026-12")))
				.andExpect(jsonPath("$.saldos[*].dia").value(contains("2026-11-30", "2026-12-31")))
				.andExpect(jsonPath("$.saldos[*].saldo").value(contains(500.00, 420.00)));
		resumo(maria, "?ano=2027")
				.andExpect(jsonPath("$.saiu").value(5.00))
				.andExpect(jsonPath("$.anterior.saiu").value(80.00));
	}

	@Test
	void contaSemMovimentoRecebeSoOMesAtualZerado() throws Exception {
		resumo(maria, "")
				.andExpect(jsonPath("$.meses[*].mes").value(contains("2026-07")))
				.andExpect(jsonPath("$.entrou").value(0.00))
				.andExpect(jsonPath("$.saiu").value(0.00))
				.andExpect(jsonPath("$.categorias").value(empty()))
				.andExpect(jsonPath("$.destinos.maiores").value(empty()));
	}

	/** Um link antigo ou digitado à mão: responde zerado, sem erro. */
	@Test
	void periodoAntesDoPrimeiroMovimentoVemVazio() throws Exception {
		deposito(maria, "10.00");

		resumo(maria, "?ano=2025")
				.andExpect(jsonPath("$.entrou").value(0.00))
				.andExpect(jsonPath("$.meses").value(empty()))
				.andExpect(jsonPath("$.saldos").value(empty()));
	}

	@ParameterizedTest
	@ValueSource(strings = { "?mes=2026-13", "?mes=2026-08", "?ano=2027", "?ano=abc", "?mes=2026-07&ano=2026" })
	void periodoInvalidoDa400(String parametros) throws Exception {
		chamar(mvc, GET, "/resumo" + parametros, maria, null, null).andExpect(status().isBadRequest());
	}

	// ---------- saldo ----------

	@Test
	void oSaldoDeCadaDiaRepeteOAnteriorQuandoNaoHaMovimento() throws Exception {
		deposito(maria, "100.00"); // dia 10
		em("2026-07-12T09:00");
		enviar(maria, joao, "30.00");
		enviar(maria, joao, "20.00"); // no fim do dia vale o último
		em("2026-07-13T09:00");

		resumo(maria, "")
				.andExpect(jsonPath("$.saldos[*].dia").value(
						contains("2026-07-10", "2026-07-11", "2026-07-12", "2026-07-13")))
				.andExpect(jsonPath("$.saldos[*].saldo").value(contains(100.00, 100.00, 50.00, 50.00)));
	}

	// ---------- categorias ----------

	@Test
	void somaPorCategoriaDaMaiorParaAMenor() throws Exception {
		deposito(maria, "1000.00");
		categorizar(maria, enviar(maria, joao, "60.00"), "LAZER");
		categorizar(maria, enviar(maria, joao, "200.00"), "MORADIA");
		categorizar(maria, enviar(maria, joao, "15.00"), "LAZER");
		categorizar(maria, enviar(maria, joao, "10.00"), "OUTROS");
		enviar(maria, joao, "90.00"); // sem categoria: soma em OUTROS

		resumo(maria, "")
				.andExpect(jsonPath("$.categorias[*].categoria").value(contains("MORADIA", "OUTROS", "LAZER")))
				.andExpect(jsonPath("$.categorias[*].total").value(contains(200.00, 100.00, 75.00)))
				.andExpect(jsonPath("$.categorias[*].quantidade").value(contains(1, 2, 2)));
		// Para o João é dinheiro que entrou: nenhuma categoria.
		resumo(joao, "").andExpect(jsonPath("$.categorias").value(empty()));
	}

	// ---------- para quem ----------

	@Test
	void asCincoMaioresSomasEORestoJunto() throws Exception {
		deposito(maria, "5000.00");
		for (int i = 1; i <= 7; i++) {
			Sessao pessoa = cadastrarELogar(mvc, "Pessoa " + i, CpfsDeTeste.gerar(1610 + i), "p" + i + "@exemplo.com");
			enviar(maria, pessoa, i + "0.00"); // 10, 20, ..., 70
			if (i == 3) {
				enviar(maria, pessoa, "100.00"); // Pessoa 3 vira a maior, com 130 em duas vezes
			}
		}

		resumo(maria, "?mes=2026-07")
				.andExpect(jsonPath("$.destinos.maiores[*].nome").value(
						contains("Pessoa 3", "Pessoa 7", "Pessoa 6", "Pessoa 5", "Pessoa 4")))
				.andExpect(jsonPath("$.destinos.maiores[0].total").value(130.00))
				.andExpect(jsonPath("$.destinos.maiores[0].quantidade").value(2))
				.andExpect(jsonPath("$.destinos.outros.pessoas").value(2))
				.andExpect(jsonPath("$.destinos.outros.total").value(30.00)) // 10 + 20
				.andExpect(jsonPath("$.destinos.outros.quantidade").value(2));
	}

	@Test
	void contaSoOQueEuEnvieiNoPeriodo() throws Exception {
		deposito(maria, "500.00");
		enviar(maria, joao, "40.00");
		enviar(joao, maria, "15.00"); // recebido não entra
		em("2026-08-02T12:00");
		enviar(maria, joao, "99.00"); // outro mês não entra

		resumo(maria, "?mes=2026-07")
				.andExpect(jsonPath("$.destinos.maiores[*].total").value(contains(40.00)))
				.andExpect(jsonPath("$.destinos.outros").isEmpty());
	}

	// ---------- auxiliares ----------

	private void em(String dataHora) {
		relogio.fixarEmBrasilia(dataHora);
	}

	private void deposito(Sessao sessao, String valor) throws Exception {
		depositar(mvc, sessao, "operacao-" + operacao++, valor).andExpect(status().isCreated());
	}

	/** Devolve o id da transação. */
	private int enviar(Sessao de, Sessao para, String valor) throws Exception {
		String resposta = transferir(mvc, de, "operacao-" + operacao++, para.numeroConta(), valor)
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(resposta, "$.transacaoId");
	}

	private void categorizar(Sessao sessao, int transacaoId, String categoria) throws Exception {
		chamar(mvc, PUT, "/transacoes/" + transacaoId + "/categoria", sessao, null,
				"{ \"categoria\": \"" + categoria + "\" }").andExpect(status().isNoContent());
	}

	/** @param parametros "" para o mês atual, ou por exemplo "?ano=2026" */
	private ResultActions resumo(Sessao sessao, String parametros) throws Exception {
		return chamar(mvc, GET, "/resumo" + parametros, sessao, null, null).andExpect(status().isOk());
	}

}

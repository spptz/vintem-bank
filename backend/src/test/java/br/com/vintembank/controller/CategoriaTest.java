package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.SENHA_PADRAO;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.comprovante;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.extrato;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/** A categoria que quem envia dá à transferência: opcional, pode mudar e só ele vê. */
@TesteDeIntegracao
@Transactional
class CategoriaTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;

	@BeforeEach
	void prepararContas() throws Exception {
		relogio.fixarEmBrasilia("2026-12-10T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1700), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1701), "joao@exemplo.com");
		depositar(mvc, maria, "deposito-1", "500.00").andExpect(status().isCreated());
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@Test
	void escolheAoEnviarETrocaDepois() throws Exception {
		int id = idDe(enviar("envio-0001", "\"LAZER\"").andExpect(jsonPath("$.categoria").value("LAZER")));

		categorizar(maria, id, "\"SAUDE\"").andExpect(status().isNoContent());

		comprovante(mvc, maria, id).andExpect(jsonPath("$.categoria").value("SAUDE"));
		extrato(mvc, maria, "").andExpect(jsonPath("$.itens[0].categoria").value("SAUDE"));
	}

	@Test
	void funcionaTambemNoPix() throws Exception {
		chamar(mvc, POST, "/pix/chaves", joao, null, "{ \"tipo\": \"EMAIL\" }").andExpect(status().isCreated());

		mvc.perform(post("/pix/transferencias").header(HttpHeaders.AUTHORIZATION, maria.bearer())
				.header("Idempotency-Key", "pix-00001").contentType(MediaType.APPLICATION_JSON).content("""
						{ "tipo": "EMAIL", "chave": "joao@exemplo.com", "contaConfirmada": "%s", "valor": 20.00,
						  "categoria": "ALIMENTACAO" }""".formatted(joao.numeroConta())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.categoria").value("ALIMENTACAO"));
	}

	@Test
	void semEscolherContaComoOutros() throws Exception {
		int id = idDe(enviar("envio-0001", "null").andExpect(jsonPath("$.categoria").value("OUTROS")));

		comprovante(mvc, maria, id).andExpect(jsonPath("$.categoria").value("OUTROS"));
	}

	@Test
	void quemRecebeuNaoVe() throws Exception {
		int id = idDe(enviar("envio-0001", "\"SAUDE\""));

		comprovante(mvc, joao, id).andExpect(status().isOk()).andExpect(jsonPath("$.categoria").isEmpty());
		extrato(mvc, joao, "").andExpect(jsonPath("$.itens[0].categoria").isEmpty());
		extrato(mvc, joao, "categoria=SAUDE").andExpect(jsonPath("$.totalItens").value(0));
	}

	@Test
	void soQuemEnviouEscolhe() throws Exception {
		int id = idDe(enviar("envio-0001", "\"SAUDE\""));
		Sessao ana = cadastrarELogar(mvc, "Ana Lima", CpfsDeTeste.gerar(1702), "ana@exemplo.com");

		categorizar(joao, id, "\"LAZER\"").andExpect(status().isUnprocessableContent());
		categorizar(ana, id, "\"LAZER\"").andExpect(status().isNotFound());
		categorizar(null, id, "\"LAZER\"").andExpect(status().isUnauthorized());
		comprovante(mvc, maria, id).andExpect(jsonPath("$.categoria").value("SAUDE"));
	}

	@Test
	void depositoNaoTemCategoria() throws Exception {
		int id = JsonPath.read(extrato(mvc, maria, "").andReturn().getResponse().getContentAsString(),
				"$.itens[0].transacaoId");

		categorizar(maria, id, "\"LAZER\"").andExpect(status().isUnprocessableContent());
	}

	@Test
	void categoriaInvalidaDa400() throws Exception {
		int id = idDe(enviar("envio-0001", "null"));

		categorizar(maria, id, "\"VIAGEM\"").andExpect(status().isBadRequest());
		categorizar(maria, id, "null").andExpect(status().isBadRequest());
		enviar("envio-0002", "\"VIAGEM\"").andExpect(status().isBadRequest());
		extrato(mvc, maria, "categoria=VIAGEM").andExpect(status().isBadRequest());
	}

	@Test
	void oExtratoFiltraPorCategoria() throws Exception {
		int lazer = idDe(enviar("envio-0001", "\"LAZER\""));
		int semCategoria = idDe(enviar("envio-0002", "null"));
		int outros = idDe(enviar("envio-0003", "\"OUTROS\""));

		extrato(mvc, maria, "categoria=LAZER")
				.andExpect(jsonPath("$.totalItens").value(1))
				.andExpect(jsonPath("$.itens[*].transacaoId").value(contains(lazer)));
		// O depósito não entra em OUTROS: categoria é só do que saiu.
		extrato(mvc, maria, "categoria=OUTROS")
				.andExpect(jsonPath("$.totalItens").value(2))
				.andExpect(jsonPath("$.itens[*].transacaoId").value(contains(outros, semCategoria)));
	}

	/** Reenviar a mesma confirmação não é outra transferência, nem desfaz a troca feita depois dela. */
	@Test
	void repetirOEnvioMantemACategoriaAtual() throws Exception {
		int id = idDe(enviar("envio-0001", "\"LAZER\""));
		categorizar(maria, id, "\"SAUDE\"").andExpect(status().isNoContent());

		enviar("envio-0001", "\"LAZER\"")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.transacaoId").value(id))
				.andExpect(jsonPath("$.categoria").value("SAUDE"));
	}

	@Test
	void encerrarAContaApagaAsCategorias() throws Exception {
		int id = idDe(enviar("envio-0001", "\"LAZER\""));
		transferir(mvc, maria, "envio-0002", joao.numeroConta(), "480.00").andExpect(status().isCreated()); // zera

		encerrarConta(mvc, maria, SENHA_PADRAO).andExpect(status().is2xxSuccessful());

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM categoria_transferencia WHERE transacao_id = ?",
				Integer.class, id)).isZero();
	}

	// ---------- auxiliares ----------

	/** Envia R$ 20,00 da Maria para o João. */
	private ResultActions enviar(String chave, String categoriaEmJson) throws Exception {
		return mvc.perform(post("/transferencias").header(HttpHeaders.AUTHORIZATION, maria.bearer())
				.header("Idempotency-Key", chave).contentType(MediaType.APPLICATION_JSON).content("""
						{ "contaDestino": "%s", "valor": 20.00, "categoria": %s }"""
						.formatted(joao.numeroConta(), categoriaEmJson)));
	}

	private static int idDe(ResultActions resposta) throws Exception {
		return JsonPath.read(resposta.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
				"$.transacaoId");
	}

	private ResultActions categorizar(Sessao sessao, int transacaoId, String categoriaEmJson) throws Exception {
		return chamar(mvc, PUT, "/transacoes/" + transacaoId + "/categoria", sessao, null,
				"{ \"categoria\": " + categoriaEmJson + " }");
	}

}

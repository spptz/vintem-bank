package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.comprovante;
import static br.com.vintembank.RequisicoesDeTeste.consultarConta;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.extrato;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

/** O estorno: uma transação nova, no sentido contrário, que nunca apaga nem muda a original. */
@TesteDeIntegracao
@Transactional
class EstornoTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao admin;
	private Sessao vitima;
	private Sessao golpista;
	private int chaves;

	@BeforeEach
	void preparar() throws Exception {
		relogio.fixarEmBrasilia("2026-12-21T14:00");
		admin = cadastrarELogar(mvc, "Ana Administradora", CpfsDeTeste.gerar(2100), "admin@exemplo.com");
		vitima = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(2101), "maria@exemplo.com");
		golpista = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(2102), "joao@exemplo.com");
		jdbc.update("UPDATE usuario SET papel = 'ADMIN' WHERE id = ?", admin.usuarioId());
		depositar(mvc, vitima, "estorno-dep-1", "1000.00").andExpect(status().isCreated());
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@Test
	void oDinheiroVoltaNumaTransacaoNova() throws Exception {
		int original = enviar("300.00");

		int estorno = JsonPath.read(corpo(estornar(original, "estorno-0001")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tipo").value("ESTORNO"))
				.andExpect(jsonPath("$.estornoDe").value(original))
				.andExpect(jsonPath("$.origem.nome").value("João Souza"))
				.andExpect(jsonPath("$.destino.nome").value("Maria da Silva"))), "$.transacaoId");

		saldo(vitima, 1000.00);
		saldo(golpista, 0.00);
		// A original continua lá, e agora diz que foi estornada.
		comprovante(mvc, vitima, original)
				.andExpect(jsonPath("$.tipo").value("TRANSFERENCIA"))
				.andExpect(jsonPath("$.estorno.transacaoId").value(estorno));
		extrato(mvc, vitima, "")
				.andExpect(jsonPath("$.itens[0].descricao").value("Estorno da transferência para João Souza"))
				.andExpect(jsonPath("$.itens[0].tipo").value("CREDITO"))
				.andExpect(jsonPath("$.itens[1].descricao").value("Transferência enviada para João Souza"));
		extrato(mvc, golpista, "")
				.andExpect(jsonPath("$.itens[0].descricao").value("Estorno da transferência de Maria da Silva"))
				.andExpect(jsonPath("$.itens[0].tipo").value("DEBITO"));
	}

	@Test
	void osDoisSaoAvisadosEOAdminFicaRegistrado() throws Exception {
		int original = enviar("300.00");
		estornar(original, "estorno-0001").andExpect(status().isCreated());

		chamar(mvc, GET, "/notificacoes", vitima, null, null)
				.andExpect(jsonPath("$.itens[0].tipo").value("ESTORNO_RECEBIDO"))
				.andExpect(jsonPath("$.itens[0].mensagem").value("Devolução da sua transferência para João Souza."))
				.andExpect(jsonPath("$.itens[0].valor").value(300.00));
		chamar(mvc, GET, "/notificacoes", golpista, null, null)
				.andExpect(jsonPath("$.itens[0].tipo").value("ESTORNO_DEBITADO"))
				.andExpect(jsonPath("$.itens[0].mensagem").value("O valor que Maria da Silva tinha enviado foi devolvido."));
		chamar(mvc, GET, "/admin/acoes", admin, null, null)
				.andExpect(jsonPath("$.itens[0].tipo").value("ESTORNAR"))
				.andExpect(jsonPath("$.itens[0].transacaoId").value(original))
				.andExpect(jsonPath("$.itens[0].conta").value(golpista.numeroConta()))
				.andExpect(jsonPath("$.itens[0].motivo").value("Golpe relatado pela vítima"));
	}

	/** O caso típico: bloqueia quem aplicou o golpe e devolve o dinheiro a quem caiu nele. */
	@Test
	void funcionaComAContaDeQuemRecebeuBloqueada() throws Exception {
		int original = enviar("300.00");
		chamar(mvc, POST, "/admin/contas/" + golpista.numeroConta() + "/bloqueio", admin, null,
				"{ \"motivo\": \"Golpe\" }").andExpect(status().isOk());

		estornar(original, "estorno-0001").andExpect(status().isCreated());

		saldo(vitima, 1000.00);
	}

	@Test
	void semSaldoRecusaEDizQuantoFalta() throws Exception {
		int original = enviar("300.00");
		transferir(mvc, golpista, "estorno-gasto", vitima.numeroConta(), "250.00").andExpect(status().isCreated());

		estornar(original, "estorno-0001")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(containsString("Faltam R$ 250,00")));
		saldo(golpista, 50.00);
	}

	@Test
	void umaTransferenciaSoEstornaUmaVez() throws Exception {
		int original = enviar("300.00");
		estornar(original, "estorno-0001").andExpect(status().isCreated());

		estornar(original, "estorno-0002").andExpect(status().isConflict());
	}

	@Test
	void repetirAMesmaChaveDevolveOMesmoEstorno() throws Exception {
		int original = enviar("300.00");
		int primeiro = JsonPath.read(corpo(estornar(original, "estorno-0001")), "$.transacaoId");

		estornar(original, "estorno-0001")
				.andExpect(status().isCreated())
				.andExpect(header().string("Idempotent-Replayed", "true"))
				.andExpect(jsonPath("$.transacaoId").value(primeiro));
		saldo(vitima, 1000.00);
	}

	@Test
	void soTransferenciasSaoEstornadas() throws Exception {
		int deposito = JsonPath.read(corpo(extrato(mvc, vitima, "")), "$.itens[0].transacaoId");
		estornar(deposito, "estorno-0001").andExpect(status().isUnprocessableContent());

		int original = enviar("300.00");
		int estorno = JsonPath.read(corpo(estornar(original, "estorno-0002")), "$.transacaoId");
		estornar(estorno, "estorno-0003").andExpect(status().isUnprocessableContent()); // estorno de estorno
		estornar(99999999, "estorno-0004").andExpect(status().isNotFound());
	}

	@Test
	void quemNaoEAdminNaoEstorna() throws Exception {
		int original = enviar("300.00");

		mvc.perform(post("/admin/transacoes/" + original + "/estorno").header(HttpHeaders.AUTHORIZATION, vitima.bearer())
				.header("Idempotency-Key", "estorno-0001").contentType(MediaType.APPLICATION_JSON)
				.content("{ \"motivo\": \"quero de volta\" }"))
				.andExpect(status().isNotFound());
		saldo(vitima, 700.00);
	}

	@Test
	void pedeChaveEMotivo() throws Exception {
		int original = enviar("300.00");

		mvc.perform(post("/admin/transacoes/" + original + "/estorno").header(HttpHeaders.AUTHORIZATION, admin.bearer())
				.contentType(MediaType.APPLICATION_JSON).content("{ \"motivo\": \"Golpe\" }"))
				.andExpect(status().isBadRequest());
		mvc.perform(post("/admin/transacoes/" + original + "/estorno").header(HttpHeaders.AUTHORIZATION, admin.bearer())
				.header("Idempotency-Key", "estorno-0001").contentType(MediaType.APPLICATION_JSON).content("{ }"))
				.andExpect(status().isBadRequest());
	}

	/** Quem devolveu não perde o limite do dia: o estorno não é uma transferência dele. */
	@Test
	void oEstornoNaoGastaOLimiteDeQuemDevolveu() throws Exception {
		int original = enviar("300.00");
		estornar(original, "estorno-0001").andExpect(status().isCreated());

		chamar(mvc, GET, "/limites", golpista, null, null).andExpect(jsonPath("$.usado").value(0.00));
		chamar(mvc, GET, "/contatos", golpista, null, null).andExpect(jsonPath("$.recentes").isEmpty());
	}

	@Test
	void naoDaParaEscolherCategoriaDeUmEstorno() throws Exception {
		int original = enviar("300.00");
		int estorno = JsonPath.read(corpo(estornar(original, "estorno-0001")), "$.transacaoId");

		chamar(mvc, PUT, "/transacoes/" + estorno + "/categoria", golpista, null, "{ \"categoria\": \"LAZER\" }")
				.andExpect(status().isUnprocessableContent());
	}

	// ---------- auxiliares ----------

	private int enviar(String valor) throws Exception {
		return JsonPath.read(corpo(transferir(mvc, vitima, "estorno-envio-" + chaves++, golpista.numeroConta(), valor)
				.andExpect(status().isCreated())), "$.transacaoId");
	}

	private ResultActions estornar(int transacaoId, String chave) throws Exception {
		return mvc.perform(post("/admin/transacoes/" + transacaoId + "/estorno")
				.header(HttpHeaders.AUTHORIZATION, admin.bearer()).header("Idempotency-Key", chave)
				.contentType(MediaType.APPLICATION_JSON).content("{ \"motivo\": \"Golpe relatado pela vítima\" }"));
	}

	private void saldo(Sessao sessao, double esperado) throws Exception {
		consultarConta(mvc, sessao).andExpect(jsonPath("$.saldo").value(esperado));
	}

	private static String corpo(ResultActions resposta) throws Exception {
		return resposta.andReturn().getResponse().getContentAsString();
	}

}

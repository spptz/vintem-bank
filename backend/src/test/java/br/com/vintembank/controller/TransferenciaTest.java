package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.transferirComentando;
import static br.com.vintembank.RequisicoesDeTeste.extrato;
import static br.com.vintembank.RequisicoesDeTeste.comprovante;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.consultarConta;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.ContasDeTeste;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.util.Normalizacao;
import jakarta.persistence.EntityManager;

@TesteDeIntegracao
@Transactional
class TransferenciaTest {

	private static final String MENSAGEM_LIMITE = "Entre 20h e 6h, a soma das transferências é limitada a "
			+ "R$ 10.000,00 por noite. Você ainda pode transferir %s até as 6h.";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;
	private int chaves;

	@BeforeEach
	void prepararContas() throws Exception {
		// Fixa o relógio de dia: sem isso, rodar os testes à noite ativaria o limite noturno.
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(500), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(501), "joao@exemplo.com");
		depositar(mvc, maria, "deposito-inicial-maria", "1000.00").andExpect(status().isCreated());
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	// ---------- obrigatório: transferência com sucesso ----------

	@Test
	void transferenciaComSucessoDevolveComprovanteCompleto() throws Exception {
		transferir(mvc, maria, "chave-transf-1", joao.numeroConta(), "250.00")
				.andExpect(status().isCreated())
				.andExpect(header().string("Idempotent-Replayed", "false"))
				.andExpect(jsonPath("$.transacaoId").isNumber())
				.andExpect(jsonPath("$.tipo").value("TRANSFERENCIA"))
				.andExpect(jsonPath("$.valor").value(250.0))
				.andExpect(jsonPath("$.dataHora").isNotEmpty())
				.andExpect(jsonPath("$.origem.nome").value("Maria da Silva"))
				.andExpect(jsonPath("$.origem.cpfMascarado").value(Normalizacao.mascararCpf(CpfsDeTeste.gerar(500))))
				.andExpect(jsonPath("$.origem.instituicao").value("Vintém Bank"))
				.andExpect(jsonPath("$.origem.agencia").value("0001"))
				.andExpect(jsonPath("$.origem.conta").value(maria.numeroConta()))
				.andExpect(jsonPath("$.destino.nome").value("João Souza"))
				.andExpect(jsonPath("$.destino.conta").value(joao.numeroConta()))
				// Comprovante não mostra saldo de ninguém.
				.andExpect(jsonPath("$..saldo").doesNotExist())
				.andExpect(jsonPath("$..saldoApos").doesNotExist());

		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(750.0));
		consultarConta(mvc, joao).andExpect(jsonPath("$.saldo").value(250.0));
	}

	@Test
	void geraUmaTransacaoEDoisLancamentosComOSaldoAposDeCadaConta() throws Exception {
		transferir(mvc, maria, "chave-transf-1", joao.numeroConta(), "250.00").andExpect(status().isCreated());
		entityManager.flush();

		Map<String, Object> transacao = jdbc.queryForMap(
				"SELECT id, conta_origem_id, conta_destino_id, valor FROM transacao WHERE chave_idempotencia = ?",
				"chave-transf-1");
		assertThat(transacao.get("conta_origem_id")).isEqualTo(contaId(maria));
		assertThat(transacao.get("conta_destino_id")).isEqualTo(contaId(joao));

		List<Map<String, Object>> lancamentos = jdbc.queryForList(
				"SELECT conta_id, tipo, valor, saldo_apos FROM lancamento WHERE transacao_id = ? ORDER BY tipo DESC",
				transacao.get("id"));
		assertThat(lancamentos).hasSize(2);
		assertThat(lancamentos.get(0)).containsEntry("tipo", "DEBITO").containsEntry("conta_id", contaId(maria));
		assertThat((BigDecimal) lancamentos.get(0).get("saldo_apos")).isEqualByComparingTo("750.00");
		assertThat(lancamentos.get(1)).containsEntry("tipo", "CREDITO").containsEntry("conta_id", contaId(joao));
		assertThat((BigDecimal) lancamentos.get(1).get("saldo_apos")).isEqualByComparingTo("250.00");
	}

	@Test
	void podeTransferirOSaldoInteiro() throws Exception {
		transferir(mvc, maria, "chave-tudo", joao.numeroConta(), "1000.00").andExpect(status().isCreated());

		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(0.0));
	}

	// ---------- obrigatório: saldo insuficiente ----------

	@Test
	void saldoInsuficienteDa422ENenhumSaldoMuda() throws Exception {
		transferir(mvc, maria, "chave-demais", joao.numeroConta(), "1000.01")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Saldo insuficiente. Seu saldo disponível é R$ 1.000,00."));

		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(1000.0));
		consultarConta(mvc, joao).andExpect(jsonPath("$.saldo").value(0.0));
		assertThat(transferenciasNoBanco()).isZero();
	}

	// ---------- obrigatório: idempotência ----------

	@Test
	void repetirAMesmaChaveNaoCobraDuasVezes() throws Exception {
		String primeira = transferir(mvc, maria, "chave-repetida", joao.numeroConta(), "100.00")
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();

		String segunda = transferir(mvc, maria, "chave-repetida", joao.numeroConta(), "100.00")
				.andExpect(status().isCreated())
				.andExpect(header().string("Idempotent-Replayed", "true"))
				.andReturn().getResponse().getContentAsString();

		assertThat(segunda).isEqualTo(primeira);
		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(900.0));
		consultarConta(mvc, joao).andExpect(jsonPath("$.saldo").value(100.0));
		assertThat(transferenciasNoBanco()).isEqualTo(1);
	}

	@Test
	void mesmaChaveComOutroValorOuOutroDestinoDa409() throws Exception {
		Sessao ana = cadastrarELogar(mvc, "Ana", CpfsDeTeste.gerar(502), "ana@exemplo.com");
		transferir(mvc, maria, "chave-repetida", joao.numeroConta(), "100.00").andExpect(status().isCreated());

		transferir(mvc, maria, "chave-repetida", joao.numeroConta(), "200.00").andExpect(status().isConflict());
		transferir(mvc, maria, "chave-repetida", ana.numeroConta(), "100.00").andExpect(status().isConflict());
		// A chave de um depósito também não serve para uma transferência.
		transferir(mvc, maria, "deposito-inicial-maria", joao.numeroConta(), "1000.00")
				.andExpect(status().isConflict());

		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(900.0));
	}

	// ---------- destino e origem ----------

	@Test
	void naoTransfereParaAPropriaConta() throws Exception {
		transferir(mvc, maria, "chave-propria", maria.numeroConta(), "10.00")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Não é possível transferir para a própria conta."));
	}

	@Test
	void contaDeDestinoInexistenteDa422() throws Exception {
		transferir(mvc, maria, "chave-inexistente", ContasDeTeste.numeroQueNaoExiste(jdbc), "10.00")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Conta de destino não encontrada."));
	}

	@Test
	void numeroDeContaComDigitoErradoDa400() throws Exception {
		transferir(mvc, maria, "chave-digito", ContasDeTeste.comDigitoErrado(joao.numeroConta()), "10.00")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[*].campo").value(hasItem("contaDestino")));
		transferir(mvc, maria, "chave-formato", "12345", "10.00").andExpect(status().isBadRequest());
	}

	@Test
	void valorInvalidoDa400() throws Exception {
		for (String valor : new String[] { "0", "-10.00", "10.001" }) {
			transferir(mvc, maria, "chave-valor-" + valor.replaceAll("\\W", "x"), joao.numeroConta(), valor)
					.andExpect(status().isBadRequest());
		}
	}

	@Test
	void destinoBloqueadoNaoRecebeESemDizerOMotivo() throws Exception {
		mudarStatus(joao, "BLOQUEADA");

		transferir(mvc, maria, "chave-bloq", joao.numeroConta(), "10.00")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A conta de destino não pode receber transferências no momento."));
		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(1000.0));
	}

	@Test
	void origemBloqueadaNaoTransfere() throws Exception {
		mudarStatus(maria, "BLOQUEADA");

		transferir(mvc, maria, "chave-bloq", joao.numeroConta(), "10.00")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Sua conta está bloqueada. Depósitos e transferências estão suspensos."));
	}

	@Test
	void semTokenNaoTransfere() throws Exception {
		Sessao semToken = new Sessao("token-invalido", 0, "");
		transferir(mvc, semToken, "chave-sem-token", joao.numeroConta(), "10.00").andExpect(status().isUnauthorized());
	}

	// ---------- comentário ----------

	@Test
	void oComentarioApareceParaOsDoisNoComprovanteENoExtrato() throws Exception {
		String resposta = transferirComentando(mvc, maria, "transf-coment-1", joao.numeroConta(), "10.00",
				"  Pizza \\n de   sexta 🍕 ")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.comentario").value("Pizza de sexta 🍕"))
				.andReturn().getResponse().getContentAsString();

		comprovante(mvc, joao, JsonPath.read(resposta, "$.transacaoId"))
				.andExpect(jsonPath("$.comentario").value("Pizza de sexta 🍕"));
		extrato(mvc, joao, "").andExpect(jsonPath("$.itens[0].comentario").value("Pizza de sexta 🍕"));
	}

	@Test
	void comentarioEhOpcionalETemNoMaximo140Caracteres() throws Exception {
		transferir(mvc, maria, "transf-coment-1", joao.numeroConta(), "10.00")
				.andExpect(status().isCreated()).andExpect(jsonPath("$.comentario").isEmpty());
		transferirComentando(mvc, maria, "transf-coment-2", joao.numeroConta(), "10.00", "   ")
				.andExpect(status().isCreated()).andExpect(jsonPath("$.comentario").isEmpty());
		transferirComentando(mvc, maria, "transf-coment-3", joao.numeroConta(), "10.00", "a".repeat(140))
				.andExpect(status().isCreated());
		transferirComentando(mvc, maria, "transf-coment-4", joao.numeroConta(), "10.00", "a".repeat(141))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("comentario"));
	}

	/** U+202E inverte o texto na tela: "R$ 001" seria lido como "R$ 100". */
	@Test
	void caracteresInvisiveisQueEnganamALeituraSaoTirados() throws Exception {
		transferirComentando(mvc, maria, "transf-coment-1", joao.numeroConta(), "10.00", "Pago \\u202E001 reais\\u0007")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.comentario").value("Pago 001 reais"));
	}

	@Test
	void mesmaChaveComOutroComentarioDa409() throws Exception {
		transferirComentando(mvc, maria, "transf-coment-1", joao.numeroConta(), "10.00", "Almoço")
				.andExpect(status().isCreated());
		transferirComentando(mvc, maria, "transf-coment-1", joao.numeroConta(), "10.00", "Almoço")
				.andExpect(status().isCreated()).andExpect(header().string("Idempotent-Replayed", "true"));
		transferirComentando(mvc, maria, "transf-coment-1", joao.numeroConta(), "10.00", "Jantar")
				.andExpect(status().isConflict());
	}

	// ---------- limite noturno (20h às 6h, R$ 10.000,00 somados) ----------

	@Test
	void aNoiteASomaDasTransferenciasNaoPassaDoLimite() throws Exception {
		depositar(mvc, maria, "deposito-extra-1", "10000.00").andExpect(status().isCreated());
		relogio.fixarEmBrasilia("2026-12-18T23:00");

		transferir(mvc, maria, "transf-noite-1", joao.numeroConta(), "6000.00").andExpect(status().isCreated());
		transferir(mvc, maria, "transf-noite-2", joao.numeroConta(), "4000.00").andExpect(status().isCreated());

		transferir(mvc, maria, "transf-noite-3", joao.numeroConta(), "0.01")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(MENSAGEM_LIMITE.formatted("R$ 0,00")));
	}

	@Test
	void depoisDaMeiaNoiteContaOQueSaiuDesdeAs20hDeOntem() throws Exception {
		depositar(mvc, maria, "deposito-extra-1", "10000.00").andExpect(status().isCreated());
		relogio.fixarEmBrasilia("2026-12-18T21:00");
		transferir(mvc, maria, "transf-noite-1", joao.numeroConta(), "8000.00").andExpect(status().isCreated());

		relogio.fixarEmBrasilia("2026-12-19T02:00");
		transferir(mvc, maria, "transf-noite-2", joao.numeroConta(), "2000.01")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(MENSAGEM_LIMITE.formatted("R$ 2.000,00")));
		transferir(mvc, maria, "transf-noite-3", joao.numeroConta(), "2000.00").andExpect(status().isCreated());
	}

	@Test
	void asSeisDaManhaOLimiteAcaba() throws Exception {
		depositar(mvc, maria, "deposito-extra-1", "10000.00").andExpect(status().isCreated());
		relogio.fixarEmBrasilia("2026-12-18T22:00");
		transferir(mvc, maria, "transf-noite-1", joao.numeroConta(), "10000.00").andExpect(status().isCreated());

		relogio.fixarEmBrasilia("2026-12-19T06:00");
		transferir(mvc, maria, "transf-manha-1", joao.numeroConta(), "1000.00").andExpect(status().isCreated());
	}

	@Test
	void oQueSaiuDeDiaNaoContaParaANoite() throws Exception {
		depositar(mvc, maria, "deposito-extra-1", "10000.00").andExpect(status().isCreated());
		depositar(mvc, maria, "deposito-extra-2", "10000.00").andExpect(status().isCreated());

		relogio.fixarEmBrasilia("2026-12-18T19:59");
		transferir(mvc, maria, "transf-dia-1", joao.numeroConta(), "12000.00").andExpect(status().isCreated());

		relogio.fixarEmBrasilia("2026-12-18T20:00");
		transferir(mvc, maria, "transf-noite-1", joao.numeroConta(), "9000.00").andExpect(status().isCreated());
	}

	@Test
	void depositosNaoContamNoLimiteNoturno() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T23:00");
		depositar(mvc, maria, "deposito-noite-1", "10000.00").andExpect(status().isCreated());

		transferir(mvc, maria, "transf-noite-1", joao.numeroConta(), "10000.00").andExpect(status().isCreated());
	}

	// ---------- Swagger ----------

	@Test
	void swaggerNaoMostraAContaDeOrigem() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(jsonPath("$.paths['/transferencias'].post.parameters[*].name").value(contains("Idempotency-Key")))
				.andExpect(jsonPath("$.paths['/contas/{numero}'].get.parameters[*].name").value(contains("numero")));
	}

	// ---------- auxiliares ----------

	private Long contaId(Sessao sessao) {
		return jdbc.queryForObject("SELECT id FROM conta WHERE usuario_id = ?", Long.class, sessao.usuarioId());
	}

	private int transferenciasNoBanco() {
		entityManager.flush();
		return jdbc.queryForObject("SELECT COUNT(*) FROM transacao WHERE tipo = 'TRANSFERENCIA' AND conta_origem_id = ?",
				Integer.class, contaId(maria));
	}

	private void mudarStatus(Sessao sessao, String status) {
		entityManager.flush();
		entityManager.clear();
		jdbc.update("UPDATE conta SET status = ? WHERE usuario_id = ?", status, sessao.usuarioId());
	}

}

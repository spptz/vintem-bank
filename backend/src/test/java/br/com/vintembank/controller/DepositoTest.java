package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.consultarConta;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import jakarta.persistence.EntityManager;

@TesteDeIntegracao
@Transactional
class DepositoTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	private Sessao maria;

	@BeforeEach
	void cadastrarMaria() throws Exception {
		maria = cadastrarELogar(mvc, "Maria", CpfsDeTeste.gerar(300), "maria@exemplo.com");
	}

	// ---------- caminho feliz ----------

	@Test
	void depositoCreditaASaldoEDevolveComprovante() throws Exception {
		depositar(mvc, maria, "chave-deposito-1", "150.00")
				.andExpect(status().isCreated())
				.andExpect(header().string("Idempotent-Replayed", "false"))
				.andExpect(jsonPath("$.transacaoId").isNumber())
				.andExpect(jsonPath("$.tipo").value("DEPOSITO"))
				.andExpect(jsonPath("$.valor").value(150.0))
				.andExpect(jsonPath("$.conta").value(maria.numeroConta()))
				.andExpect(jsonPath("$.saldoApos").value(150.0))
				.andExpect(jsonPath("$.dataHora").isNotEmpty());

		consultarConta(mvc, maria)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.numero").value(maria.numeroConta()))
				.andExpect(jsonPath("$.saldo").value(150.0))
				.andExpect(jsonPath("$.status").value("ATIVA"));
	}

	@Test
	void depositoGeraUmaTransacaoSemOrigemEUmLancamentoDeCredito() throws Exception {
		depositar(mvc, maria, "chave-deposito-1", "150.00").andExpect(status().isCreated());
		entityManager.flush();

		Map<String, Object> transacao = jdbc.queryForMap("""
				SELECT t.tipo, t.valor, t.conta_origem_id, t.chave_idempotencia FROM transacao t
				JOIN conta c ON c.id = t.conta_destino_id WHERE c.usuario_id = ?""", maria.usuarioId());
		assertThat(transacao.get("tipo")).isEqualTo("DEPOSITO");
		assertThat((BigDecimal) transacao.get("valor")).isEqualByComparingTo("150.00");
		assertThat(transacao.get("conta_origem_id")).isNull();
		assertThat(transacao.get("chave_idempotencia")).isEqualTo("chave-deposito-1");

		Map<String, Object> lancamento = jdbc.queryForMap("""
				SELECT l.tipo, l.valor, l.saldo_apos FROM lancamento l
				JOIN conta c ON c.id = l.conta_id WHERE c.usuario_id = ?""", maria.usuarioId());
		assertThat(lancamento.get("tipo")).isEqualTo("CREDITO");
		assertThat((BigDecimal) lancamento.get("saldo_apos")).isEqualByComparingTo("150.00");
	}

	@Test
	void centavosSomamSemErroDeArredondamento() throws Exception {
		// Com double, 0.10 + 0.20 dá 0.30000000000000004. Com BigDecimal, dá 0.30.
		depositar(mvc, maria, "chave-centavos-1", "0.10").andExpect(status().isCreated());
		depositar(mvc, maria, "chave-centavos-2", "0.20")
				.andExpect(status().isCreated())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("\"saldoApos\":0.30")));

		assertThat(saldoNoBanco()).isEqualByComparingTo("0.30");
	}

	@Test
	void valorSemCentavosVoltaComDuasCasas() throws Exception {
		depositar(mvc, maria, "chave-inteiro-1", "150")
				.andExpect(status().isCreated())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("\"valor\":150.00")));
	}

	// ---------- idempotência ----------

	@Test
	void repetirAMesmaChaveDevolveOComprovanteOriginalSemDepositarDeNovo() throws Exception {
		String primeira = depositar(mvc, maria, "chave-repetida-1", "100.00")
				.andExpect(status().isCreated())
				.andExpect(header().string("Idempotent-Replayed", "false"))
				.andReturn().getResponse().getContentAsString();

		String segunda = depositar(mvc, maria, "chave-repetida-1", "100.00")
				.andExpect(status().isCreated())
				.andExpect(header().string("Idempotent-Replayed", "true"))
				.andReturn().getResponse().getContentAsString();

		assertThat(segunda).isEqualTo(primeira); // mesmo id, mesmo horário, mesmo saldo após
		assertThat(saldoNoBanco()).isEqualByComparingTo("100.00");
		assertThat(quantidadeDeTransacoes()).isEqualTo(1);
	}

	@Test
	void mesmaChaveComOutroValorDa409() throws Exception {
		depositar(mvc, maria, "chave-repetida-1", "100.00").andExpect(status().isCreated());

		depositar(mvc, maria, "chave-repetida-1", "999.00")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith(
						"Esta chave de idempotência já foi usada em outra operação")));

		assertThat(saldoNoBanco()).isEqualByComparingTo("100.00");
	}

	@Test
	void outroUsuarioNaoRecebeOComprovanteDeQuemUsouAChaveAntes() throws Exception {
		depositar(mvc, maria, "chave-da-maria-1", "100.00").andExpect(status().isCreated());
		Sessao joao = cadastrarELogar(mvc, "João", CpfsDeTeste.gerar(301), "joao@exemplo.com");

		// Mesmo valor e mesma chave, mas outra conta: não é "o mesmo depósito".
		depositar(mvc, joao, "chave-da-maria-1", "100.00").andExpect(status().isConflict());
	}

	@Test
	void semOCabecalhoIdempotencyKeyDa400() throws Exception {
		depositar(mvc, maria, null, "100.00")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith(
						"Envie o cabeçalho Idempotency-Key")));
	}

	@Test
	void chaveForaDoFormatoDa400() throws Exception {
		depositar(mvc, maria, "curta", "100.00").andExpect(status().isBadRequest());
		depositar(mvc, maria, "tem espaço e acentuação", "100.00").andExpect(status().isBadRequest());
	}

	// ---------- validação do valor ----------

	@Test
	void valorZeroNegativoOuComTresCasasDa400() throws Exception {
		for (String valor : new String[] { "0", "0.00", "-5.00", "10.001" }) {
			depositar(mvc, maria, "chave-invalida-" + valor.replace(".", "").replace("-", "m"), valor)
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.campos[*].campo").value(hasItem("valor")));
		}
		assertThat(saldoNoBanco()).isEqualByComparingTo("0.00");
	}

	@Test
	void valorQueNaoEhNumeroDa400() throws Exception {
		mvc.perform(post("/depositos")
				.header("Authorization", maria.bearer())
				.header("Idempotency-Key", "chave-texto-1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{ \"valor\": \"cem reais\" }"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void ateDezMilPassaAcimaDissoDa422() throws Exception {
		depositar(mvc, maria, "chave-teto-1", "10000.00").andExpect(status().isCreated());

		depositar(mvc, maria, "chave-teto-2", "10000.01")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.title").value("Operação não permitida"))
				.andExpect(jsonPath("$.detail").value("O valor máximo por depósito é R$ 10.000,00."));

		assertThat(saldoNoBanco()).isEqualByComparingTo("10000.00");
	}

	// ---------- status da conta e segurança ----------

	@Test
	void contaBloqueadaConsultaMasNaoDeposita() throws Exception {
		mudarStatusDaConta("BLOQUEADA");

		depositar(mvc, maria, "chave-bloqueada-1", "50.00")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(
						"Sua conta está bloqueada. Depósitos e transferências estão suspensos."));

		consultarConta(mvc, maria)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("BLOQUEADA"))
				.andExpect(jsonPath("$.saldo").value(0.0));
	}

	@Test
	void semTokenNaoDeposita() throws Exception {
		mvc.perform(post("/depositos")
				.header("Idempotency-Key", "chave-sem-token")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{ \"valor\": 100.00 }"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void cadaUsuarioSoVeAPropriaConta() throws Exception {
		depositar(mvc, maria, "chave-maria-1", "500.00").andExpect(status().isCreated());
		Sessao joao = cadastrarELogar(mvc, "João", CpfsDeTeste.gerar(302), "joao@exemplo.com");

		consultarConta(mvc, joao)
				.andExpect(jsonPath("$.numero").value(joao.numeroConta()))
				.andExpect(jsonPath("$.saldo").value(0.0));
	}

	@Test
	void swaggerMostraOCabecalhoEEscondeOUsuarioLogado() throws Exception {
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/v3/api-docs"))
				.andExpect(status().isOk())
				// O depósito pede só o cabeçalho; o id do usuário vem do token e não aparece para o cliente.
				.andExpect(jsonPath("$.paths['/depositos'].post.parameters[*].name")
						.value(org.hamcrest.Matchers.contains("Idempotency-Key")))
				// Sem nenhum parâmetro, o Swagger nem cria o campo "parameters".
				.andExpect(jsonPath("$.paths['/conta'].get.parameters").doesNotExist());
	}

	// ---------- auxiliares ----------

	private BigDecimal saldoNoBanco() {
		entityManager.flush();
		return jdbc.queryForObject("SELECT saldo FROM conta WHERE usuario_id = ?", BigDecimal.class, maria.usuarioId());
	}

	private int quantidadeDeTransacoes() {
		entityManager.flush();
		return jdbc.queryForObject("""
				SELECT COUNT(*) FROM transacao t JOIN conta c ON c.id = t.conta_destino_id
				WHERE c.usuario_id = ?""", Integer.class, maria.usuarioId());
	}

	private void mudarStatusDaConta(String status) {
		entityManager.flush();
		entityManager.clear();
		jdbc.update("UPDATE conta SET status = ? WHERE usuario_id = ?", status, maria.usuarioId());
	}

}

package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.buscarDestinatario;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.ContasDeTeste;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import jakarta.persistence.EntityManager;

/** Contatos salvos e recentes, da tela de transferir. */
@TesteDeIntegracao
@Transactional
class ContatoTest {

	private static final String SENHA = "senhaForte123";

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
	private Sessao ana;
	private int operacao;

	@BeforeEach
	void prepararContas() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1530), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1531), "joao@exemplo.com");
		ana = cadastrarELogar(mvc, "Ana Lima", CpfsDeTeste.gerar(1532), "ana@exemplo.com");
		depositar(mvc, maria, "deposito-inicial", "1000.00").andExpect(status().isCreated());
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@ParameterizedTest
	@CsvSource({ "GET, /contatos", "POST, /contatos", "PUT, /contatos/1", "DELETE, /contatos/1" })
	void semTokenNenhumaRotaResponde(String metodo, String rota) throws Exception {
		chamar(mvc, HttpMethod.valueOf(metodo), rota, null, null, "{}").andExpect(status().isUnauthorized());
	}

	// ---------- salvos ----------

	@Test
	void salvarRenomearEExcluir() throws Exception {
		int id = idDe(salvar(maria, joao, " Irmão ").andExpect(jsonPath("$.apelido").value("Irmão"))
				.andExpect(jsonPath("$.nome").value("João Souza"))
				.andExpect(jsonPath("$.conta").value(joao.numeroConta())));
		idDe(salvar(maria, ana, null).andExpect(jsonPath("$.apelido").isEmpty()));

		// Em ordem alfabética pelo que aparece na tela: Ana Lima, Irmão.
		listar(maria).andExpect(jsonPath("$.salvos[*].nome").value(contains("Ana Lima", "João Souza")));

		renomear(maria, id, "").andExpect(status().isOk()).andExpect(jsonPath("$.apelido").isEmpty());
		excluir(maria, id).andExpect(status().isNoContent());
		listar(maria).andExpect(jsonPath("$.salvos[*].nome").value(contains("Ana Lima")));
	}

	@Test
	void oContatoMostraONomeAtualDoTitularENuncaDadosDele() throws Exception {
		salvar(maria, joao, null);
		chamar(mvc, PATCH, "/perfil", joao, null, "{ \"nome\": \"João Souza Filho\" }").andExpect(status().isOk());

		String lista = listar(maria).andExpect(jsonPath("$.salvos[0].nome").value("João Souza Filho"))
				.andReturn().getResponse().getContentAsString();
		assertThat(lista).doesNotContain("joao@exemplo.com").doesNotContain("cpf").doesNotContain("saldo");
	}

	@Test
	void osContatosDeUmaPessoaSaoSoDela() throws Exception {
		int id = idDe(salvar(maria, joao, "Irmão"));

		listar(joao).andExpect(jsonPath("$.salvos").value(empty()));
		renomear(ana, id, "Hackeado").andExpect(status().isNotFound());
		excluir(ana, id).andExpect(status().isNotFound());
		listar(maria).andExpect(jsonPath("$.salvos[0].apelido").value("Irmão"));
	}

	@Test
	void recusaRepetidoAPropriaContaEInexistente() throws Exception {
		salvar(maria, joao, null).andExpect(status().isCreated());
		salvar(maria, joao, "De novo").andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Esta conta já está nos seus contatos."));
		salvar(maria, maria, null).andExpect(status().isUnprocessableContent());
		salvar(maria, ContasDeTeste.numeroQueNaoExiste(jdbc), null).andExpect(status().isNotFound());
		salvar(maria, ana.numeroConta(), "a".repeat(41)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("apelido"));
	}

	/** Salvar contatos também mostra o nome do titular, então não pode ser um atalho para descobrir nomes. */
	@Test
	void salvarContasInexistentesGastaOMesmoLimiteDaBusca() throws Exception {
		String inexistente = ContasDeTeste.numeroQueNaoExiste(jdbc);
		for (int i = 0; i < 10; i++) {
			salvar(maria, inexistente, null).andExpect(status().isNotFound());
			buscarDestinatario(mvc, maria, inexistente).andExpect(status().isNotFound());
		}

		salvar(maria, joao, null).andExpect(status().isTooManyRequests());
	}

	@Test
	void noMaximoCinquentaContatos() throws Exception {
		entityManager.flush();
		for (int i = 0; i < 50; i++) {
			jdbc.update("INSERT INTO usuario (nome, cpf, email, senha_hash, criado_em) VALUES ('X', ?, ?, 'h', NOW())",
					"9%010d".formatted(i), "cheio" + i + "@teste.com");
			jdbc.update("INSERT INTO conta (usuario_id, numero) VALUES (LAST_INSERT_ID(), ?)", "cheio-" + i);
			jdbc.update("""
					INSERT INTO contato (conta_id, conta_contato_id, criado_em)
					SELECT c.id, LAST_INSERT_ID(), NOW() FROM conta c WHERE c.usuario_id = ?""", maria.usuarioId());
		}

		salvar(maria, joao, null).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail")
						.value("Você já tem 50 contatos, o máximo. Exclua um para salvar outro."));
	}

	// ---------- recentes ----------

	@Test
	void recentesSaoOsUltimosDestinatariosSemRepetirESemOsJaSalvos() throws Exception {
		enviar(maria, joao);
		enviar(maria, ana);
		enviar(maria, joao);
		enviar(joao, maria); // quem só me enviou não entra: recentes são para quem eu envio

		listar(maria).andExpect(jsonPath("$.recentes[*].nome").value(contains("João Souza", "Ana Lima")));

		salvar(maria, joao, null);
		listar(maria).andExpect(jsonPath("$.recentes[*].nome").value(contains("Ana Lima")));
	}

	@Test
	void quemEncerrouAContaSaiDosRecentes() throws Exception {
		enviar(maria, ana);
		transferir(mvc, ana, "devolucao-1", maria.numeroConta(), "10.00").andExpect(status().isCreated());
		encerrarConta(mvc, ana, SENHA).andExpect(status().isNoContent());
		entityManager.flush();
		entityManager.clear();

		listar(maria).andExpect(jsonPath("$.recentes").value(empty()));
	}

	// ---------- LGPD ----------

	@Test
	void meusDadosIncluiOsContatosEEncerrarAContaOsApaga() throws Exception {
		salvar(joao, ana, "Colega");
		chamar(mvc, GET, "/perfil/meus-dados", joao, null, null)
				.andExpect(jsonPath("$.contatos[0].apelido").value("Colega"));

		encerrarConta(mvc, joao, SENHA).andExpect(status().isNoContent());

		entityManager.flush();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM contato k JOIN conta c ON c.id = k.conta_id "
				+ "WHERE c.usuario_id = ?", Integer.class, joao.usuarioId())).isZero();
	}

	// ---------- auxiliares ----------

	private void enviar(Sessao de, Sessao para) throws Exception {
		transferir(mvc, de, "transferencia-" + operacao++, para.numeroConta(), "10.00")
				.andExpect(status().isCreated());
	}

	private ResultActions listar(Sessao sessao) throws Exception {
		return chamar(mvc, GET, "/contatos", sessao, null, null).andExpect(status().isOk());
	}

	private ResultActions salvar(Sessao sessao, Sessao outra, String apelido) throws Exception {
		return salvar(sessao, outra.numeroConta(), apelido);
	}

	private ResultActions salvar(Sessao sessao, String conta, String apelido) throws Exception {
		String valor = apelido == null ? "null" : "\"" + apelido + "\"";
		return chamar(mvc, POST, "/contatos", sessao, null,
				"{ \"conta\": \"" + conta + "\", \"apelido\": " + valor + " }");
	}

	private ResultActions renomear(Sessao sessao, int id, String apelido) throws Exception {
		return chamar(mvc, PUT, "/contatos/" + id, sessao, null, "{ \"apelido\": \"" + apelido + "\" }");
	}

	private ResultActions excluir(Sessao sessao, int id) throws Exception {
		return chamar(mvc, DELETE, "/contatos/" + id, sessao, null, null);
	}

	private static int idDe(ResultActions resposta) throws Exception {
		return JsonPath.read(resposta.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
				"$.id");
	}

}

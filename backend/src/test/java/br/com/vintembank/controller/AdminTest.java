package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/** O painel de administração: quem entra, o que vê, bloqueio e o registro de tudo. */
@TesteDeIntegracao
@Transactional
class AdminTest {

	private static final String MOTIVO = "{ \"motivo\": \"Golpe relatado pela vítima\" }";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	@Autowired
	private jakarta.persistence.EntityManager entityManager;

	private Sessao admin;
	private Sessao maria;
	private Sessao joao;

	@BeforeEach
	void preparar() throws Exception {
		relogio.fixarEmBrasilia("2026-12-21T14:00");
		admin = cadastrarELogar(mvc, "Ana Administradora", CpfsDeTeste.gerar(2000), "admin@exemplo.com");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(2001), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(2002), "joao@exemplo.com");
		promover(admin);
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	// ---------- quem entra ----------

	@ParameterizedTest
	@ValueSource(strings = { "/admin/contas", "/admin/acoes", "/admin/transacoes/1", "/admin/nada" })
	void paraQuemNaoEAdminAAreaNaoExiste(String rota) throws Exception {
		chamar(mvc, GET, rota, maria, null, null).andExpect(status().isNotFound());
		chamar(mvc, GET, rota, null, null, null).andExpect(status().isUnauthorized());
	}

	@Test
	void naoAdminNaoBloqueiaNinguem() throws Exception {
		chamar(mvc, POST, "/admin/contas/" + joao.numeroConta() + "/bloqueio", maria, null, MOTIVO)
				.andExpect(status().isNotFound());
		conta(joao).andExpect(jsonPath("$.conta.status").value("ATIVA"));
	}

	/** O papel é conferido no banco a cada pedido: tirar o papel vale na hora, com o mesmo token. */
	@Test
	void tirarOPapelValeNaHora() throws Exception {
		chamar(mvc, GET, "/admin/contas", admin, null, null).andExpect(status().isOk());

		jdbc.update("UPDATE usuario SET papel = 'CLIENTE' WHERE id = ?", admin.usuarioId());

		chamar(mvc, GET, "/admin/contas", admin, null, null).andExpect(status().isNotFound());
	}

	@Test
	void oFrontSabeQuemEAdmin() throws Exception {
		chamar(mvc, POST, "/auth/login", null, null, """
				{ "identificador": "admin@exemplo.com", "senha": "senhaForte123" }""")
				.andExpect(jsonPath("$.usuario.admin").value(true));
		chamar(mvc, POST, "/auth/login", null, null, """
				{ "identificador": "maria@exemplo.com", "senha": "senhaForte123" }""")
				.andExpect(jsonPath("$.usuario.admin").value(false));
	}

	// ---------- achar contas ----------

	@Test
	void achaPorParteDoNomeEmailCpfOuConta() throws Exception {
		buscar("maria").andExpect(jsonPath("$.itens[*].numero").value(contains(maria.numeroConta())));
		buscar("SOUZA").andExpect(jsonPath("$.itens[*].numero").value(contains(joao.numeroConta())));
		buscar("joao@exemplo.com").andExpect(jsonPath("$.itens[*].numero").value(contains(joao.numeroConta())));
		buscar(CpfsDeTeste.gerar(2001)).andExpect(jsonPath("$.itens[*].numero").value(contains(maria.numeroConta())));
		buscar(maria.numeroConta()).andExpect(jsonPath("$.itens[*].nome").value(contains("Maria da Silva")));
		buscar("").andExpect(jsonPath("$.total").value(3));
		// Os curingas do LIKE são texto comum: "%" não acha todo mundo.
		buscar("%").andExpect(jsonPath("$.itens", hasSize(0)));
		buscar("maria").andExpect(jsonPath("$.itens[0].cpfMascarado").value("***." + CpfsDeTeste.gerar(2001).substring(3, 6)
				+ "." + CpfsDeTeste.gerar(2001).substring(6, 9) + "-**"));
	}

	@Test
	void veOExtratoDeOutraContaEIssoFicaRegistrado() throws Exception {
		depositar(mvc, maria, "admin-dep-1", "100.00").andExpect(status().isCreated());

		chamar(mvc, GET, "/admin/contas/" + maria.numeroConta() + "/extrato", admin, null, null)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itens[0].descricao").value("Depósito"));

		acoes().andExpect(jsonPath("$.itens[0].tipo").value("VER_EXTRATO"))
				.andExpect(jsonPath("$.itens[0].admin").value("Ana Administradora"))
				.andExpect(jsonPath("$.itens[0].titular").value("Maria da Silva"));
	}

	// ---------- bloqueio ----------

	@Test
	void bloquearSuspendeOsEnviosEAvisaODono() throws Exception {
		depositar(mvc, joao, "admin-dep-2", "100.00").andExpect(status().isCreated());

		bloquear(joao).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("BLOQUEADA"));

		transferir(mvc, joao, "admin-envio-1", maria.numeroConta(), "10.00").andExpect(status().isUnprocessableContent());
		chamar(mvc, GET, "/notificacoes", joao, null, null)
				.andExpect(jsonPath("$.itens[0].tipo").value("CONTA_BLOQUEADA"));
		conta(joao).andExpect(jsonPath("$.historico[0].tipo").value("BLOQUEAR"))
				.andExpect(jsonPath("$.historico[0].motivo").value("Golpe relatado pela vítima"));

		chamar(mvc, DELETE, "/admin/contas/" + joao.numeroConta() + "/bloqueio", admin, null, MOTIVO)
				.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ATIVA"));
		transferir(mvc, joao, "admin-envio-2", maria.numeroConta(), "10.00").andExpect(status().isCreated());
		chamar(mvc, GET, "/notificacoes", joao, null, null)
				.andExpect(jsonPath("$.itens[0].tipo").value("CONTA_DESBLOQUEADA"));
	}

	@Test
	void regrasDoBloqueio() throws Exception {
		bloquear(admin).andExpect(status().isUnprocessableContent()); // a própria conta
		bloquear(joao).andExpect(status().isOk());
		bloquear(joao).andExpect(status().isUnprocessableContent()); // já está
		chamar(mvc, DELETE, "/admin/contas/" + maria.numeroConta() + "/bloqueio", admin, null, MOTIVO)
				.andExpect(status().isUnprocessableContent()); // não está
		chamar(mvc, POST, "/admin/contas/" + maria.numeroConta() + "/bloqueio", admin, null, "{ \"motivo\": \" \" }")
				.andExpect(status().isBadRequest()); // sem motivo
		chamar(mvc, POST, "/admin/contas/999999-9/bloqueio", admin, null, MOTIVO).andExpect(status().isNotFound());
	}

	// ---------- auxiliares ----------

	/**
	 * Direto no banco, como o comando do servidor faz. O clear() esquece o usuário que o Hibernate já tinha lido
	 * nesta transação: no site, cada pedido é uma transação nova e lê do banco.
	 */
	private void promover(Sessao sessao) {
		jdbc.update("UPDATE usuario SET papel = 'ADMIN' WHERE id = ?", sessao.usuarioId());
		entityManager.clear();
	}

	private ResultActions buscar(String termo) throws Exception {
		return chamar(mvc, GET, "/admin/contas?busca=" + termo, admin, null, null).andExpect(status().isOk());
	}

	private ResultActions conta(Sessao sessao) throws Exception {
		return chamar(mvc, GET, "/admin/contas/" + sessao.numeroConta(), admin, null, null).andExpect(status().isOk());
	}

	private ResultActions bloquear(Sessao sessao) throws Exception {
		return chamar(mvc, POST, "/admin/contas/" + sessao.numeroConta() + "/bloqueio", admin, null, MOTIVO);
	}

	private ResultActions acoes() throws Exception {
		return chamar(mvc, GET, "/admin/acoes", admin, null, null).andExpect(status().isOk());
	}

}

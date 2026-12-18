package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrar;
import static br.com.vintembank.RequisicoesDeTeste.cookieDeSessao;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static br.com.vintembank.RequisicoesDeTeste.renovar;
import static br.com.vintembank.RequisicoesDeTeste.sair;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.TesteDeIntegracao;
import jakarta.persistence.EntityManager;

/** Refresh token: cookie, rotação, detecção de reuso, inatividade, sessão máxima e logout. */
@TesteDeIntegracao
@Transactional
class SessaoTest {

	private static final String EMAIL = "maria@exemplo.com";
	private static final String SENHA = "senhaForte123";
	private static final String SESSAO_TERMINOU = "Sua sessão terminou. Entre de novo.";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	@Autowired
	private EntityManager entityManager;

	private Instant inicio;
	private String refreshDoCadastro;

	@BeforeEach
	void prepararSessao() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		inicio = relogio.instant();
		refreshDoCadastro = cookieDeSessao(
				cadastrar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1100), EMAIL, SENHA).andExpect(status().isCreated()));
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	// ---------- o cookie ----------

	@Test
	void loginEntregaORefreshTokenNumCookieProtegidoENuncaNoCorpo() throws Exception {
		ResultActions resposta = login(mvc, EMAIL, SENHA)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Secure")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/auth")))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=600")));

		String refresh = cookieDeSessao(resposta);
		assertThat(refresh).hasSizeGreaterThanOrEqualTo(43);
		assertThat(resposta.andReturn().getResponse().getContentAsString()).doesNotContain(refresh);
	}

	@Test
	void cadastroJaComecaUmaSessao() {
		assertThat(refreshDoCadastro).isNotNull();
	}

	@Test
	void oBancoGuardaSoOHashDoToken() throws Exception {
		entityManager.flush();
		List<String> hashes = jdbc.queryForList("""
				SELECT r.hash_token FROM refresh_token r JOIN usuario u ON u.id = r.usuario_id
				WHERE u.email = ?""", String.class, EMAIL);

		assertThat(hashes).containsExactly(sha256(refreshDoCadastro)).doesNotContain(refreshDoCadastro);
	}

	// ---------- renovação e rotação ----------

	@Test
	void renovarDevolveTokenDeAcessoNovoUsuarioContaEUmRefreshTokenNovo() throws Exception {
		ResultActions resposta = renovar(mvc, refreshDoCadastro)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.usuario.nome").value("Maria da Silva"))
				.andExpect(jsonPath("$.conta.numero").isNotEmpty());

		String novoRefresh = cookieDeSessao(resposta);
		assertThat(novoRefresh).isNotNull().isNotEqualTo(refreshDoCadastro);

		// O token de acesso novo funciona.
		String token = JsonPath.read(resposta.andReturn().getResponse().getContentAsString(), "$.token");
		mvc.perform(get("/conta").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andExpect(status().isOk());
	}

	@Test
	void tokenReusadoDepoisDaJanelaDerrubaASessaoInteira() throws Exception {
		String segundo = cookieDeSessao(renovar(mvc, refreshDoCadastro).andExpect(status().isOk()));

		// 11 segundos depois, alguém usa de novo o token antigo: só pode ser uma cópia.
		avancar(Duration.ofSeconds(11));
		renovar(mvc, refreshDoCadastro)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value(SESSAO_TERMINOU))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

		// O token que o dono legítimo tinha também morreu: a sessão inteira foi revogada.
		renovar(mvc, segundo).andExpect(status().isUnauthorized());
	}

	@Test
	void reusoDentroDaJanelaDa409SemDerrubarASessao() throws Exception {
		String segundo = cookieDeSessao(renovar(mvc, refreshDoCadastro).andExpect(status().isOk()));

		// 2 segundos depois: outra aba renovando junto. Não é roubo.
		avancar(Duration.ofSeconds(2));
		renovar(mvc, refreshDoCadastro)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Renovação simultânea"));

		renovar(mvc, segundo).andExpect(status().isOk());
	}

	// ---------- inatividade e tempo máximo ----------

	@Test
	void parado10MinutosASessaoTermina() throws Exception {
		avancar(Duration.ofMinutes(10));

		renovar(mvc, refreshDoCadastro).andExpect(status().isUnauthorized());
	}

	@Test
	void usandoAntesDos10MinutosAContagemRecomeca() throws Exception {
		avancar(Duration.ofMinutes(9));
		String segundo = cookieDeSessao(renovar(mvc, refreshDoCadastro).andExpect(status().isOk()));

		// 18 minutos depois do login, mas só 9 desde a última renovação: continua valendo.
		avancar(Duration.ofMinutes(9));
		renovar(mvc, segundo).andExpect(status().isOk());
	}

	@Test
	void mesmoUsandoASessaoTerminaEm8Horas() throws Exception {
		String atual = refreshDoCadastro;
		for (int minutos = 9; minutos < 8 * 60; minutos += 9) {
			relogio.fixarEm(inicio.plus(Duration.ofMinutes(minutos)));
			atual = cookieDeSessao(renovar(mvc, atual).andExpect(status().isOk()));
		}
		// O último cookie dura só até o fim da sessão: 7h57 + 3 minutos = 8h.
		relogio.fixarEm(inicio.plus(Duration.ofHours(8)));

		renovar(mvc, atual).andExpect(status().isUnauthorized());
	}

	@Test
	void pertoDoFimDaSessaoOCookieDuraSoOQueFalta() throws Exception {
		String atual = refreshDoCadastro;
		ResultActions ultima = null;
		for (int minutos = 9; minutos <= 477; minutos += 9) {
			relogio.fixarEm(inicio.plus(Duration.ofMinutes(minutos)));
			ultima = renovar(mvc, atual).andExpect(status().isOk());
			atual = cookieDeSessao(ultima);
		}
		// Última renovação às 7h57: faltam só 3 minutos (180 s) para as 8h, e não os 10 de sempre.
		ultima.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=180")));
	}

	// ---------- logout ----------

	@Test
	void logoutRevogaASessaoEApagaOCookie() throws Exception {
		sair(mvc, refreshDoCadastro)
				.andExpect(status().isNoContent())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

		renovar(mvc, refreshDoCadastro).andExpect(status().isUnauthorized());
	}

	@Test
	void logoutDeUmaSessaoNaoDerrubaOutrosAparelhos() throws Exception {
		String doCelular = cookieDeSessao(login(mvc, EMAIL, SENHA));

		sair(mvc, refreshDoCadastro).andExpect(status().isNoContent());

		renovar(mvc, doCelular).andExpect(status().isOk());
	}

	@Test
	void logoutSemCookieTambemResponde204() throws Exception {
		sair(mvc, null).andExpect(status().isNoContent());
	}

	// ---------- tokens inválidos ----------

	@Test
	void semCookieOuComCookieInventadoDa401() throws Exception {
		renovar(mvc, null)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value(SESSAO_TERMINOU));
		renovar(mvc, "um-token-que-ninguem-emitiu-0123456789abcdefghijk").andExpect(status().isUnauthorized());
	}

	@Test
	void contaEncerradaNaoRenova() throws Exception {
		entityManager.flush();
		entityManager.clear();
		jdbc.update("UPDATE conta c JOIN usuario u ON u.id = c.usuario_id SET c.status = 'ENCERRADA' WHERE u.email = ?",
				EMAIL);

		renovar(mvc, refreshDoCadastro)
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
	}

	// ---------- auxiliares ----------

	private void avancar(Duration tempo) {
		relogio.fixarEm(relogio.instant().plus(tempo));
	}

	private static String sha256(String valor) throws Exception {
		return HexFormat.of().formatHex(
				MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8)));
	}

}

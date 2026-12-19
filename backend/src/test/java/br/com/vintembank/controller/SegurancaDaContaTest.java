package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.alterarSenha;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.consultarConta;
import static br.com.vintembank.RequisicoesDeTeste.cookieDeSessao;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.encerrarOutrasSessoes;
import static br.com.vintembank.RequisicoesDeTeste.extrato;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static br.com.vintembank.RequisicoesDeTeste.renovar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import jakarta.persistence.EntityManager;

/** Trocar a senha, sair dos outros dispositivos e encerrar a conta. */
@TesteDeIntegracao
@Transactional
class SegurancaDaContaTest {

	private static final String EMAIL = "maria@exemplo.com";
	private static final String SENHA = "senhaForte123";
	private static final String SENHA_ERRADA = "senhaErrada999";
	private static final String NOVA_SENHA = "outraSenha456";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	@Autowired
	private EntityManager entityManager;

	private Sessao maria;
	private String esteAparelho;
	private String outroAparelho;

	@BeforeEach
	void prepararDoisAparelhos() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1310), EMAIL);
		esteAparelho = cookieDeSessao(login(mvc, EMAIL, SENHA));
		outroAparelho = cookieDeSessao(login(mvc, EMAIL, SENHA));
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@ParameterizedTest
	@ValueSource(strings = { "/auth/senha", "/auth/sessoes/encerrar-outras", "/auth/encerrar-conta" })
	void soOCookieNaoBastaPrecisaDoToken(String rota) throws Exception {
		chamar(mvc, POST, rota, null, esteAparelho, "{}").andExpect(status().isUnauthorized());
	}

	// ---------- alterar senha ----------

	@Test
	void trocarASenhaValeNoProximoLoginESoDerrubaOsOutrosAparelhos() throws Exception {
		alterarSenha(mvc, maria, esteAparelho, SENHA, NOVA_SENHA).andExpect(status().isNoContent());

		login(mvc, EMAIL, SENHA).andExpect(status().isUnauthorized());
		login(mvc, EMAIL, NOVA_SENHA).andExpect(status().isOk());
		renovar(mvc, outroAparelho).andExpect(status().isUnauthorized());
		renovar(mvc, esteAparelho).andExpect(status().isOk());
	}

	@Test
	void senhaAtualErradaDa422NoCampoENadaMuda() throws Exception {
		alterarSenha(mvc, maria, esteAparelho, SENHA_ERRADA, NOVA_SENHA)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.title").value("Senha incorreta"))
				.andExpect(jsonPath("$.campos[0].campo").value("senhaAtual"));

		login(mvc, EMAIL, SENHA).andExpect(status().isOk());
		renovar(mvc, outroAparelho).andExpect(status().isOk());
	}

	@Test
	void errosAquiENoLoginSomamNoMesmoLimite() throws Exception {
		for (int i = 0; i < 2; i++) {
			login(mvc, EMAIL, SENHA_ERRADA).andExpect(status().isUnauthorized());
			alterarSenha(mvc, maria, esteAparelho, SENHA_ERRADA, NOVA_SENHA)
					.andExpect(status().isUnprocessableContent());
		}

		alterarSenha(mvc, maria, esteAparelho, SENHA_ERRADA, NOVA_SENHA)
				.andExpect(status().isTooManyRequests())
				.andExpect(header().string(HttpHeaders.RETRY_AFTER, "900"));

		// Bloqueado, nem a senha certa passa, aqui ou no login.
		alterarSenha(mvc, maria, esteAparelho, SENHA, NOVA_SENHA).andExpect(status().isTooManyRequests());
		login(mvc, EMAIL, SENHA).andExpect(status().isTooManyRequests());
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "curta1", "somenteletras", "1234567890" })
	void aNovaSenhaSegueAsRegrasDoCadastro(String fraca) throws Exception {
		alterarSenha(mvc, maria, esteAparelho, SENHA, fraca)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("novaSenha"));
	}

	@Test
	void aNovaSenhaPrecisaSerDiferenteDaAtual() throws Exception {
		alterarSenha(mvc, maria, esteAparelho, SENHA, SENHA)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A nova senha precisa ser diferente da atual."));
	}

	// ---------- sair dos outros dispositivos ----------

	@Test
	void sairDosOutrosMantemSoEsteAparelho() throws Exception {
		encerrarOutrasSessoes(mvc, maria, esteAparelho).andExpect(status().isNoContent());

		renovar(mvc, outroAparelho).andExpect(status().isUnauthorized());
		renovar(mvc, esteAparelho).andExpect(status().isOk());
	}

	@Test
	void cookieDeOutraPessoaNaoPoupaNadaENaoADerruba() throws Exception {
		cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1311), "joao@exemplo.com");
		String doJoao = cookieDeSessao(login(mvc, "joao@exemplo.com", SENHA));

		// O token é da Maria, mas o cookie é do João.
		encerrarOutrasSessoes(mvc, maria, doJoao).andExpect(status().isNoContent());

		renovar(mvc, esteAparelho).andExpect(status().isUnauthorized());
		renovar(mvc, doJoao).andExpect(status().isOk());
	}

	@Test
	void semCookieSaiDeTodos() throws Exception {
		encerrarOutrasSessoes(mvc, maria, null).andExpect(status().isNoContent());

		renovar(mvc, esteAparelho).andExpect(status().isUnauthorized());
		renovar(mvc, outroAparelho).andExpect(status().isUnauthorized());
	}

	// ---------- encerrar conta ----------

	@Test
	void encerrarComSaldoZeroImpedeLoginESessoesEMantemOHistorico() throws Exception {
		Sessao joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1311), "joao@exemplo.com");
		depositar(mvc, maria, "deposito-1", "50.00").andExpect(status().isCreated());
		transferir(mvc, maria, "transferencia-1", joao.numeroConta(), "50.00").andExpect(status().isCreated());

		encerrarConta(mvc, maria, SENHA)
				.andExpect(status().isNoContent())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

		login(mvc, EMAIL, SENHA).andExpect(status().isForbidden());
		renovar(mvc, esteAparelho).andExpect(status().isUnauthorized());
		renovar(mvc, outroAparelho).andExpect(status().isUnauthorized());
		extrato(mvc, joao, "")
				.andExpect(jsonPath("$.itens[0].descricao").value("Transferência recebida de Maria da Silva"));
	}

	@Test
	void depoisDeEncerradaOTokenQueSobrouNaoMovimentaNemAlteraNada() throws Exception {
		encerrarConta(mvc, maria, SENHA).andExpect(status().isNoContent());

		depositar(mvc, maria, "deposito-1", "50.00").andExpect(status().isUnprocessableContent());
		chamar(mvc, PATCH, "/perfil", maria, null, "{ \"nome\": \"Outro\" }").andExpect(status().isForbidden());
		encerrarConta(mvc, maria, SENHA).andExpect(status().isUnprocessableContent());
	}

	@Test
	void comSaldoNaoEncerra() throws Exception {
		depositar(mvc, maria, "deposito-1", "50.00").andExpect(status().isCreated());

		encerrarConta(mvc, maria, SENHA)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(containsString("Seu saldo é R$ 50,00.")));

		consultarConta(mvc, maria).andExpect(jsonPath("$.status").value("ATIVA"));
		renovar(mvc, esteAparelho).andExpect(status().isOk());
	}

	@Test
	void comASenhaErradaNaoEncerra() throws Exception {
		encerrarConta(mvc, maria, SENHA_ERRADA)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.campos[0].campo").value("senha"));

		consultarConta(mvc, maria).andExpect(jsonPath("$.status").value("ATIVA"));
	}

	@Test
	void contaBloqueadaNaoPodeSerEncerradaPeloDono() throws Exception {
		entityManager.flush();
		entityManager.clear();
		assertThat(jdbc.update("UPDATE conta SET status = 'BLOQUEADA' WHERE usuario_id = ?", maria.usuarioId()))
				.isEqualTo(1);

		encerrarConta(mvc, maria, SENHA)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Sua conta está bloqueada e não pode ser encerrada no momento."));
	}

}

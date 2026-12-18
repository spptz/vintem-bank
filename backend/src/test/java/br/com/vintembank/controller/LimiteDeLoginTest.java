package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrar;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.TesteDeIntegracao;
import jakarta.persistence.EntityManager;

/** Limite de tentativas: 5 senhas erradas seguidas bloqueiam o login por 15 minutos. */
@TesteDeIntegracao
@Transactional
class LimiteDeLoginTest {

	private static final String EMAIL = "maria@exemplo.com";
	private static final String SENHA = "senhaForte123";
	private static final String SENHA_ERRADA = "senhaErrada999";
	private static final String MENSAGEM_DE_BLOQUEIO =
			"Muitas tentativas de login sem sucesso. Por segurança, tente de novo em 15 minutos.";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	private String cpf;

	@BeforeEach
	void cadastrarMaria() throws Exception {
		cpf = CpfsDeTeste.gerar(100);
		cadastrar(mvc, "Maria", cpf, EMAIL, SENHA).andExpect(status().isCreated());
	}

	@Test
	void quatroErrosDao401EOQuintoBloqueiaCom429() throws Exception {
		for (int i = 0; i < 4; i++) {
			login(mvc, EMAIL, SENHA_ERRADA).andExpect(status().isUnauthorized());
		}

		login(mvc, EMAIL, SENHA_ERRADA)
				.andExpect(status().isTooManyRequests())
				.andExpect(header().string(HttpHeaders.RETRY_AFTER, "900"))
				.andExpect(jsonPath("$.title").value("Login bloqueado temporariamente"))
				.andExpect(jsonPath("$.detail").value(MENSAGEM_DE_BLOQUEIO));
	}

	@Test
	void duranteOBloqueioNemASenhaCertaEntra() throws Exception {
		errarSenha(5);

		login(mvc, EMAIL, SENHA)
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.detail").value(MENSAGEM_DE_BLOQUEIO));
	}

	@Test
	void depoisDoPrazoOLoginVoltaAFuncionarEZeraOBloqueio() throws Exception {
		errarSenha(5);

		// Simula que os 15 minutos passaram, mexendo direto no banco.
		// Antes, grava o que o Hibernate tem em memória e limpa o cache dele; sem isso,
		// ele continuaria usando a cópia antiga do usuário e ignoraria a mudança feita por SQL.
		entityManager.flush();
		entityManager.clear();
		jdbc.update("UPDATE usuario SET bloqueado_ate = UTC_TIMESTAMP(6) - INTERVAL 1 SECOND WHERE email = ?", EMAIL);

		login(mvc, EMAIL, SENHA).andExpect(status().isOk());

		entityManager.flush();
		assertThat(jdbc.queryForObject("SELECT bloqueado_ate IS NULL FROM usuario WHERE email = ?", Boolean.class, EMAIL))
				.isTrue();
		assertThat(falhasNoBanco()).isZero();
	}

	@Test
	void loginCertoZeraOContador() throws Exception {
		errarSenha(4);
		login(mvc, EMAIL, SENHA).andExpect(status().isOk());

		// Se o contador não tivesse zerado, o 1º destes já bloquearia.
		for (int i = 0; i < 4; i++) {
			login(mvc, EMAIL, SENHA_ERRADA).andExpect(status().isUnauthorized());
		}
		assertThat(falhasNoBanco()).isEqualTo(4);
	}

	@Test
	void errosPorEmailEPorCpfSomamNoMesmoContador() throws Exception {
		for (int i = 0; i < 3; i++) {
			login(mvc, EMAIL, SENHA_ERRADA).andExpect(status().isUnauthorized());
		}
		login(mvc, cpf, SENHA_ERRADA).andExpect(status().isUnauthorized());

		login(mvc, CpfsDeTeste.formatar(cpf), SENHA_ERRADA).andExpect(status().isTooManyRequests());
	}

	@Test
	void identificadorInexistenteSempreDa401() throws Exception {
		for (int i = 0; i < 7; i++) {
			login(mvc, "ninguem@exemplo.com", SENHA)
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.detail").value("E-mail/CPF ou senha incorretos."));
		}
	}

	@Test
	void errosDeUmUsuarioNaoAfetamOutro() throws Exception {
		cadastrar(mvc, "João", CpfsDeTeste.gerar(101), "joao@exemplo.com", SENHA).andExpect(status().isCreated());

		errarSenha(5);

		login(mvc, "joao@exemplo.com", SENHA).andExpect(status().isOk());
	}

	private void errarSenha(int vezes) throws Exception {
		for (int i = 0; i < vezes; i++) {
			login(mvc, EMAIL, SENHA_ERRADA);
		}
	}

	private int falhasNoBanco() {
		entityManager.flush(); // grava no banco o que ainda está só na memória do Hibernate
		return jdbc.queryForObject("SELECT falhas_login FROM usuario WHERE email = ?", Integer.class, EMAIL);
	}

}

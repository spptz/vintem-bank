package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrar;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Logins que dão errado, com a transação de cada requisição sendo confirmada ou desfeita de verdade.
 *
 * Não é @Transactional, de propósito. Com ela, o teste inteiro vira uma transação só, e um erro que
 * aparece apenas no commit fica escondido. Foi assim que o login com e-mail inexistente passou nos
 * testes e deu erro 500 em produção, revelando quem tinha conta.
 */
@TesteDeIntegracao
class LoginComoEmProducaoTest {

	private static final String EMAIL = "como-em-producao@exemplo.com";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void cadastrarMaria() throws Exception {
		cadastrar(mvc, "Maria", CpfsDeTeste.gerar(1450), EMAIL, "senhaForte123").andExpect(status().isCreated());
	}

	@AfterEach
	void limpar() {
		LimpezaDeTeste.apagarUsuario(jdbc, EMAIL);
	}

	@Test
	void naoDaParaDescobrirQuemTemConta() throws Exception {
		String senhaErrada = respostaDe(EMAIL);

		assertThat(respostaDe("ninguem@exemplo.com")).isEqualTo(senhaErrada);
		assertThat(respostaDe(CpfsDeTeste.gerar(1451))).isEqualTo(senhaErrada);
		assertThat(respostaDe("nem-email-nem-cpf")).isEqualTo(senhaErrada);
	}

	@Test
	void oErroDeSenhaFicaContadoMesmoComARespostaDeErro() throws Exception {
		login(mvc, EMAIL, "senhaErrada999").andExpect(status().isUnauthorized());

		assertThat(jdbc.queryForObject("SELECT falhas_login FROM usuario WHERE email = ?", Integer.class, EMAIL))
				.isEqualTo(1);
	}

	private String respostaDe(String identificador) throws Exception {
		return login(mvc, identificador, "senhaErrada999")
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();
	}

}

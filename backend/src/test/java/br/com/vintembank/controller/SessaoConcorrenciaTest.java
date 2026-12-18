package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrar;
import static br.com.vintembank.RequisicoesDeTeste.cookieDeSessao;
import static br.com.vintembank.RequisicoesDeTeste.renovar;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import br.com.vintembank.Concorrencia;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Várias abas abertas, todas renovando a sessão no mesmo instante com o mesmo refresh token.
 * Não é @Transactional: cada requisição tem a própria transação, como em produção.
 */
@TesteDeIntegracao
class SessaoConcorrenciaTest {

	private static final String EMAIL = "concorrencia-sessao@exemplo.com";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void limpar() {
		LimpezaDeTeste.apagarUsuario(jdbc, EMAIL);
	}

	@Test
	void dezAbasRenovandoJuntasUmaVenceAsOutrasTentamDeNovoENinguemEDeslogado() throws Exception {
		String refresh = cookieDeSessao(
				cadastrar(mvc, "Maria", CpfsDeTeste.gerar(1200), EMAIL, "senhaForte123").andExpect(status().isCreated()));

		List<MockHttpServletResponse> respostas = Concorrencia.dispararAoMesmoTempo(10,
				i -> renovar(mvc, refresh).andReturn().getResponse());

		// O token fica travado: uma renovação acontece, e as outras nove o encontram já usado.
		assertThat(respostas).extracting(MockHttpServletResponse::getStatus).containsOnlyOnce(200);
		assertThat(respostas).extracting(MockHttpServletResponse::getStatus).filteredOn(s -> s == 409).hasSize(9);

		// A sessão continua viva: o token novo, entregue à aba que venceu, funciona.
		MockHttpServletResponse vencedora = respostas.stream().filter(r -> r.getStatus() == 200).findFirst().orElseThrow();
		String novoRefresh = vencedora.getHeaders("Set-Cookie").stream()
				.filter(c -> c.startsWith("vintem_refresh="))
				.map(c -> c.substring("vintem_refresh=".length(), c.indexOf(';')))
				.findFirst().orElseThrow();
		renovar(mvc, novoRefresh).andExpect(status().isOk());
	}

}

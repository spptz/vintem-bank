package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.consultarConta;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.Concorrencia;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Dez administradores (ou dez cliques) estornando a mesma transferência ao mesmo tempo: só um passa.
 * Não é @Transactional: cada pedido precisa da sua transação, como em produção.
 */
@TesteDeIntegracao
class EstornoConcorrenciaTest {

	private static final String[] EMAILS = { "estc-admin@exemplo.com", "estc-maria@exemplo.com", "estc-joao@exemplo.com" };

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void limpar() {
		LimpezaDeTeste.apagarUsuarios(jdbc, EMAILS);
	}

	@Test
	void estornosSimultaneosDaMesmaTransferenciaPassamUmaVezSo() throws Exception {
		Sessao admin = cadastrarELogar(mvc, "Admin", CpfsDeTeste.gerar(2200), EMAILS[0]);
		Sessao maria = cadastrarELogar(mvc, "Maria", CpfsDeTeste.gerar(2201), EMAILS[1]);
		Sessao joao = cadastrarELogar(mvc, "João", CpfsDeTeste.gerar(2202), EMAILS[2]);
		jdbc.update("UPDATE usuario SET papel = 'ADMIN' WHERE id = ?", admin.usuarioId());
		depositar(mvc, maria, "estc-deposito", "500.00").andExpect(status().isCreated());
		int original = JsonPath.read(transferir(mvc, maria, "estc-envio-1", joao.numeroConta(), "200.00")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.transacaoId");

		List<Integer> respostas = Concorrencia.dispararAoMesmoTempo(10, i -> mvc.perform(
				post("/admin/transacoes/" + original + "/estorno").header(HttpHeaders.AUTHORIZATION, admin.bearer())
						.header("Idempotency-Key", "estc-estorno-" + i).contentType(MediaType.APPLICATION_JSON)
						.content("{ \"motivo\": \"Teste\" }"))
				.andReturn().getResponse().getStatus());

		assertThat(respostas).filteredOn(s -> s == 201).hasSize(1);
		assertThat(respostas).filteredOn(s -> s == 409).hasSize(9);
		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(500.00));
		consultarConta(mvc, joao).andExpect(jsonPath("$.saldo").value(0.00));
	}

}

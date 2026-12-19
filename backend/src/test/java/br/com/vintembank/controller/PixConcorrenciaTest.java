package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import br.com.vintembank.Concorrencia;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Pix e limites com requisições simultâneas, e erros que precisam ficar gravados.
 * Não é @Transactional: cada requisição confirma (ou desfaz) a própria transação, como em produção.
 */
@TesteDeIntegracao
class PixConcorrenciaTest {

	private static final String MARIA = "concorrencia-pix-maria@exemplo.com";
	private static final String JOAO = "concorrencia-pix-joao@exemplo.com";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;

	@BeforeEach
	void prepararContas() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria", CpfsDeTeste.gerar(1520), MARIA);
		joao = cadastrarELogar(mvc, "João", CpfsDeTeste.gerar(1521), JOAO);
	}

	@AfterEach
	void limpar() {
		relogio.voltarAoNormal();
		LimpezaDeTeste.apagarUsuarios(jdbc, MARIA, JOAO);
	}

	@Test
	void dozeCadastrosJuntosCriamSoCincoChaves() throws Exception {
		List<Integer> codigos = Concorrencia.dispararAoMesmoTempo(12, i -> codigo(cadastrarChave(maria, "ALEATORIA")));

		assertThat(codigos).filteredOn(c -> c == 201).hasSize(5);
		assertThat(codigos).filteredOn(c -> c == 422).hasSize(7);
	}

	@RepeatedTest(3)
	void oMesmoTelefoneCadastradoPorDoisAoMesmoTempoFicaComUmSo() throws Exception {
		for (Sessao sessao : List.of(maria, joao)) {
			chamar(mvc, PUT, "/perfil/telefone", sessao, null, "{ \"telefone\": \"(31) 98765-4321\" }")
					.andExpect(status().isOk());
		}

		List<Integer> codigos = Concorrencia.dispararAoMesmoTempo(2,
				i -> codigo(cadastrarChave(i == 0 ? maria : joao, "TELEFONE")));

		assertThat(codigos).containsExactlyInAnyOrder(201, 409);
	}

	/** Se as duas passassem, a chave ficaria com o e-mail antigo, que já não é de ninguém. */
	@RepeatedTest(3)
	void trocarOEmailECadastraLoComoChaveJuntosNaoDeixaAChaveAntiga() throws Exception {
		String novo = "novo-" + MARIA;
		Concorrencia.dispararAoMesmoTempo(2, i -> codigo(i == 0
				? cadastrarChave(maria, "EMAIL")
				: chamar(mvc, PATCH, "/perfil", maria, null,
						"{ \"email\": \"" + novo + "\", \"senhaAtual\": \"senhaForte123\" }")));

		String email = jdbc.queryForObject("SELECT email FROM usuario WHERE id = ?", String.class, maria.usuarioId());
		String chave = jdbc.queryForObject("""
				SELECT p.valor FROM chave_pix p JOIN conta c ON c.id = p.conta_id WHERE c.usuario_id = ?""",
				String.class, maria.usuarioId());
		jdbc.update("UPDATE usuario SET email = ? WHERE id = ?", MARIA, maria.usuarioId()); // para a limpeza achar

		assertThat(chave).isEqualTo(email);
	}

	@Test
	void pixSimultaneosNaoPassamJuntosDoLimite() throws Exception {
		depositar(mvc, maria, "pix-conc-deposito", "1000.00").andExpect(status().isCreated());
		chamar(mvc, PUT, "/limites/diario", maria, null, "{ \"valor\": 300.00 }").andExpect(status().isOk());
		cadastrarChave(joao, "EMAIL").andExpect(status().isCreated());

		List<Integer> codigos = Concorrencia.dispararAoMesmoTempo(10, i -> codigo(mvc.perform(
				post("/pix/transferencias")
						.header(HttpHeaders.AUTHORIZATION, maria.bearer())
						.header("Idempotency-Key", "pix-conc-" + i)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "tipo": "EMAIL", "chave": "%s", "contaConfirmada": "%s", "valor": 100.00 }"""
								.formatted(JOAO, joao.numeroConta())))));

		assertThat(codigos).filteredOn(c -> c == 201).hasSize(3);
		assertThat(codigos).filteredOn(c -> c == 422).hasSize(7);
		assertThat(jdbc.queryForObject("SELECT saldo FROM conta WHERE usuario_id = ?", BigDecimal.class,
				joao.usuarioId())).isEqualByComparingTo("300.00");
	}

	@Test
	void senhaErradaAoAumentarOLimiteFicaContada() throws Exception {
		String corpo = "{ \"valor\": 30000.00, \"senhaAtual\": \"senhaErrada999\" }";
		for (int i = 0; i < 4; i++) {
			chamar(mvc, PUT, "/limites/diario", maria, null, corpo).andExpect(status().isUnprocessableContent());
		}

		chamar(mvc, PUT, "/limites/diario", maria, null, corpo).andExpect(status().isTooManyRequests());
	}

	private ResultActions cadastrarChave(Sessao sessao, String tipo) throws Exception {
		return chamar(mvc, POST, "/pix/chaves", sessao, null, "{ \"tipo\": \"" + tipo + "\" }");
	}

	private static int codigo(ResultActions resposta) {
		return resposta.andReturn().getResponse().getStatus();
	}

}

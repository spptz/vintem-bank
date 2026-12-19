package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/** Limite diário: R$ 20.000 das 6h às 20h, com diminuição imediata e aumento só depois de 24 horas. */
@TesteDeIntegracao
@Transactional
class LimiteDiarioTest {

	private static final String SENHA = "senhaForte123";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;
	private int operacao;

	@BeforeEach
	void prepararContas() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1510), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1511), "joao@exemplo.com");
		for (int i = 0; i < 5; i++) {
			depositar(mvc, maria, "deposito-" + i, "10000.00").andExpect(status().isCreated());
		}
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@Test
	void aSomaDoDiaNaoPassaDoLimiteERecomecaNaManhaSeguinte() throws Exception {
		enviar("15000.00").andExpect(status().isCreated());
		enviar("5000.01").andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Seu limite é de R$ 20.000,00 por dia, das 6h às 20h. "
						+ "Você ainda pode transferir R$ 5.000,00 hoje."));
		enviar("5000.00").andExpect(status().isCreated());
		limites().andExpect(jsonPath("$.periodo").value("DIA"))
				.andExpect(jsonPath("$.usado").value(20000.00))
				.andExpect(jsonPath("$.disponivel").value(0.00));

		relogio.fixarEmBrasilia("2026-12-19T06:00");
		enviar("20000.00").andExpect(status().isCreated());
	}

	@Test
	void diminuirValeNaHoraESemSenha() throws Exception {
		enviar("3000.00").andExpect(status().isCreated());

		alterar("1000.00", null).andExpect(status().isOk())
				.andExpect(jsonPath("$.limiteDiario").value(1000.00))
				.andExpect(jsonPath("$.disponivel").value(0.00)); // já usou mais do que o novo limite

		enviar("0.01").andExpect(status().isUnprocessableContent());
	}

	@Test
	void aumentarSoValeDepoisDe24Horas() throws Exception {
		alterar("30000.00", SENHA).andExpect(status().isOk())
				.andExpect(jsonPath("$.limiteDiario").value(20000.00))
				.andExpect(jsonPath("$.aumento.valor").value(30000.00))
				.andExpect(jsonPath("$.aumento.valeEm").value("2026-12-19T17:00:00Z"));

		relogio.fixarEmBrasilia("2026-12-19T13:59:59");
		enviar("20000.01").andExpect(status().isUnprocessableContent());

		relogio.fixarEmBrasilia("2026-12-19T14:00");
		limites().andExpect(jsonPath("$.limiteDiario").value(30000.00))
				.andExpect(jsonPath("$.aumento").isEmpty());
		enviar("30000.00").andExpect(status().isCreated());
	}

	/** Sem isso, bastaria diminuir e "voltar ao normal" para o aumento valer na hora. */
	@Test
	void voltarAoLimiteAntigoDepoisDeDiminuirTambemEspera() throws Exception {
		alterar("100.00", null).andExpect(status().isOk());
		alterar("20000.00", SENHA).andExpect(jsonPath("$.limiteDiario").value(100.00));

		enviar("100.01").andExpect(status().isUnprocessableContent());
	}

	@Test
	void informarOLimiteAtualCancelaOAumento() throws Exception {
		alterar("30000.00", SENHA).andExpect(status().isOk());
		alterar("20000.00", null).andExpect(status().isOk()).andExpect(jsonPath("$.aumento").isEmpty());

		relogio.fixarEmBrasilia("2026-12-20T14:00");
		limites().andExpect(jsonPath("$.limiteDiario").value(20000.00));
	}

	@Test
	void umSegundoAumentoNaoAproveitaAEsperaDoPrimeiro() throws Exception {
		alterar("21000.00", SENHA).andExpect(status().isOk());
		relogio.fixarEmBrasilia("2026-12-19T13:00");
		alterar("90000.00", SENHA).andExpect(jsonPath("$.aumento.valeEm").value("2026-12-20T16:00:00Z"));

		relogio.fixarEmBrasilia("2026-12-19T15:00");
		limites().andExpect(jsonPath("$.limiteDiario").value(20000.00));
	}

	@Test
	void aumentarSemSenhaDa400EComSenhaErrada422() throws Exception {
		alterar("30000.00", null).andExpect(status().isBadRequest());
		alterar("30000.00", "senhaErrada999").andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.campos[0].campo").value("senhaAtual"));

		limites().andExpect(jsonPath("$.aumento").isEmpty());
	}

	@ParameterizedTest
	@ValueSource(strings = { "-0.01", "10.001", "null" })
	void valorInvalidoDa400(String valor) throws Exception {
		alterar(valor, SENHA).andExpect(status().isBadRequest());
	}

	@Test
	void acimaDoMaximoDa422() throws Exception {
		alterar("100000.01", SENHA).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("O limite máximo é de R$ 100.000,00."));
	}

	@Test
	void aNoiteValeOMenorEntreOLimiteDaContaEODoBanco() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T21:00");
		limites().andExpect(jsonPath("$.periodo").value("NOITE"))
				.andExpect(jsonPath("$.limiteAgora").value(10000.00));

		alterar("500.00", null).andExpect(status().isOk());
		enviar("500.01").andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Entre 20h e 6h, a soma das transferências é limitada a "
						+ "R$ 500,00 por noite. Você ainda pode transferir R$ 500,00 até as 6h."));
	}

	private ResultActions enviar(String valor) throws Exception {
		return transferir(mvc, maria, "transferencia-" + operacao++, joao.numeroConta(), valor);
	}

	private ResultActions limites() throws Exception {
		return chamar(mvc, GET, "/limites", maria, null, null).andExpect(status().isOk());
	}

	private ResultActions alterar(String valor, String senha) throws Exception {
		String campoDaSenha = senha == null ? "" : ", \"senhaAtual\": \"" + senha + "\"";
		return chamar(mvc, PUT, "/limites/diario", maria, null, "{ \"valor\": " + valor + campoDaSenha + " }");
	}

}

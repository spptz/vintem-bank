package br.com.vintembank.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import br.com.vintembank.TesteDeIntegracao;

/** O endpoint que o Docker consulta para saber se a API está pronta. */
@TesteDeIntegracao
class SaudeTest {

	@Autowired
	private MockMvc mvc;

	@Test
	void respondeSemLoginESemDetalhes() throws Exception {
		mvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				// Qual é o banco e como ele está é assunto interno.
				.andExpect(jsonPath("$.components").doesNotExist());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/actuator/env", "/actuator/heapdump", "/actuator/beans" })
	void osOutrosEndpointsContinuamFechados(String rota) throws Exception {
		mvc.perform(get(rota)).andExpect(status().isUnauthorized());
	}

}

package br.com.vintembank.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Limite de contas e de erros por endereço de internet, com os valores de produção.
 * Cada teste usa endereços só seus, porque a contagem fica na memória e passa de um teste para o outro.
 */
@TesteDeIntegracao
@Transactional
@TestPropertySource(properties = {
		"vintem.limite-por-origem.falhas.maximo=30",
		"vintem.limite-por-origem.cadastros.maximo=5" })
class LimitePorOrigemTest {

	private static final String SENHA = "senhaForte123";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RelogioDeTeste relogio;

	private int proximoCpf = 1400;

	@BeforeEach
	void pararRelogio() {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@Test
	void aSextaContaDaMesmaRedeEsperaUmaHora() throws Exception {
		for (int i = 0; i < 5; i++) {
			cadastrar("10.1.0.1", "conta" + i + "@exemplo.com").andExpect(status().isCreated());
		}

		cadastrar("10.1.0.1", "sexta@exemplo.com")
				.andExpect(status().isTooManyRequests())
				.andExpect(header().string(HttpHeaders.RETRY_AFTER, "3600"))
				.andExpect(jsonPath("$.detail")
						.value("Muitas contas criadas a partir desta rede. Tente de novo em 60 minutos."));
		cadastrar("10.1.0.2", "outra-rede@exemplo.com").andExpect(status().isCreated());

		avancar(Duration.ofHours(1));
		cadastrar("10.1.0.1", "sexta@exemplo.com").andExpect(status().isCreated());
	}

	/** %63 é a letra "c": para o Spring, é a mesma rota. Escrevê-la de outro jeito não pode escapar do limite. */
	@Test
	void enderecoCodificadoContaNoMesmoLimite() throws Exception {
		for (int i = 0; i < 5; i++) {
			cadastrar("10.5.0.1", "conta" + i + "@exemplo.com").andExpect(status().isCreated());
		}

		String cpf = CpfsDeTeste.gerar(proximoCpf++);
		enviar("10.5.0.1", "/auth/%63adastro", """
				{ "nome": "Teste", "cpf": "%s", "email": "sexta@exemplo.com", "senha": "%s" }""".formatted(cpf, SENHA))
				.andExpect(status().isTooManyRequests());
	}

	@Test
	void cadastroComErroNaoGastaUmaDasCincoContas() throws Exception {
		for (int i = 0; i < 10; i++) {
			cadastrar("10.2.0.1", "email-invalido").andExpect(status().isBadRequest());
		}
		for (int i = 0; i < 5; i++) {
			cadastrar("10.2.0.1", "valida" + i + "@exemplo.com").andExpect(status().isCreated());
		}
	}

	@Test
	void trintaErrosContraContasDiferentesBloqueiamARede() throws Exception {
		// Uma senha comum testada em muitas contas: o limite por usuário, sozinho, nunca perceberia.
		for (int i = 0; i < 30; i++) {
			login("10.3.0.1", "pessoa" + i + "@exemplo.com", "123456").andExpect(status().isUnauthorized());
		}

		login("10.3.0.1", "pessoa31@exemplo.com", "123456")
				.andExpect(status().isTooManyRequests())
				.andExpect(header().string(HttpHeaders.RETRY_AFTER, "900"))
				.andExpect(jsonPath("$.detail")
						.value("Muitas tentativas a partir desta rede. Tente de novo em 15 minutos."));
		login("10.3.0.2", "pessoa31@exemplo.com", "123456").andExpect(status().isUnauthorized());

		avancar(Duration.ofMinutes(15));
		login("10.3.0.1", "pessoa31@exemplo.com", "123456").andExpect(status().isUnauthorized());
	}

	@Test
	void quemAcertaASenhaNaoGastaTentativas() throws Exception {
		cadastrar("10.4.0.1", "maria@exemplo.com").andExpect(status().isCreated());

		for (int i = 0; i < 40; i++) {
			login("10.4.0.1", "maria@exemplo.com", SENHA).andExpect(status().isOk());
		}
	}

	private ResultActions cadastrar(String endereco, String email) throws Exception {
		String cpf = CpfsDeTeste.gerar(proximoCpf++);
		return enviar(endereco, "/auth/cadastro", """
				{ "nome": "Teste", "cpf": "%s", "email": "%s", "senha": "%s" }""".formatted(cpf, email, SENHA));
	}

	private ResultActions login(String endereco, String email, String senha) throws Exception {
		return enviar(endereco, "/auth/login", """
				{ "identificador": "%s", "senha": "%s" }""".formatted(email, senha));
	}

	private ResultActions enviar(String endereco, String rota, String corpo) throws Exception {
		return mvc.perform(post(URI.create(rota)).contentType(MediaType.APPLICATION_JSON).content(corpo).with(requisicao -> {
			requisicao.setRemoteAddr(endereco);
			return requisicao;
		}));
	}

	private void avancar(Duration tempo) {
		assertThat(tempo).isPositive();
		relogio.fixarEm(relogio.instant().plus(tempo));
	}

}

package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.util.Normalizacao;

/** Dados pessoais, telefone, endereço e download dos próprios dados. */
@TesteDeIntegracao
@Transactional
class PerfilTest {

	private static final String CPF_MARIA = CpfsDeTeste.gerar(1300);
	private static final String ENDERECO = """
			{ "cep": "30535-901", "logradouro": "Avenida Dom José Gaspar", "numero": "500",
			  "complemento": "Prédio 34", "bairro": "Coração Eucarístico", "cidade": "Belo Horizonte", "uf": "mg" }""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;

	@BeforeEach
	void prepararContas() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CPF_MARIA, "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1301), "joao@exemplo.com");
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	// ---------- consulta ----------

	@Test
	void perfilNovoVemSemTelefoneESemEndereco() throws Exception {
		perfil(maria)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Maria da Silva"))
				.andExpect(jsonPath("$.email").value("maria@exemplo.com"))
				.andExpect(jsonPath("$.cpfMascarado").value(Normalizacao.mascararCpf(CPF_MARIA)))
				.andExpect(jsonPath("$.telefone").isEmpty())
				.andExpect(jsonPath("$.endereco").isEmpty())
				.andExpect(jsonPath("$.agencia").value("0001"))
				.andExpect(jsonPath("$.conta").value(maria.numeroConta()));
	}

	@ParameterizedTest
	@CsvSource({ "GET, /perfil", "PATCH, /perfil", "PUT, /perfil/telefone", "DELETE, /perfil/telefone",
			"PUT, /perfil/endereco", "DELETE, /perfil/endereco", "GET, /perfil/meus-dados" })
	void semTokenNenhumaRotaResponde(String metodo, String rota) throws Exception {
		chamar(mvc, HttpMethod.valueOf(metodo), rota, null, null, "{}").andExpect(status().isUnauthorized());
	}

	// ---------- nome e e-mail ----------

	@Test
	void alterarSoONomeNaoMexeNoEmail() throws Exception {
		alterar(maria, "{ \"nome\": \"  Maria Souza  \" }")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Maria Souza"))
				.andExpect(jsonPath("$.email").value("maria@exemplo.com"));
	}

	@Test
	void oEmailNovoPassaASerOLogin() throws Exception {
		alterarEmail(maria, "Maria.Nova@Exemplo.com", "senhaForte123")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("maria.nova@exemplo.com"));

		login(mvc, "maria.nova@exemplo.com", "senhaForte123").andExpect(status().isOk());
		login(mvc, "maria@exemplo.com", "senhaForte123").andExpect(status().isUnauthorized());
	}

	@Test
	void emailDeOutraPessoaDa409ENadaMuda() throws Exception {
		alterar(maria, """
				{ "nome": "Outro Nome", "email": "JOAO@exemplo.com", "senhaAtual": "senhaForte123" }""")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Já existe uma conta com este e-mail."));

		perfil(maria).andExpect(jsonPath("$.nome").value("Maria da Silva"));
	}

	@Test
	void trocarOEmailSemASenhaDa400() throws Exception {
		alterar(maria, "{ \"email\": \"nova@exemplo.com\" }")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Informe a senha atual para trocar o e-mail."));

		perfil(maria).andExpect(jsonPath("$.email").value("maria@exemplo.com"));
	}

	@Test
	void trocarOEmailComASenhaErradaNaoMudaNadaNemRevelaQuemTemCadastro() throws Exception {
		for (String email : new String[] { "nova@exemplo.com", "joao@exemplo.com" }) {
			alterar(maria, """
					{ "nome": "Outro Nome", "email": "%s", "senhaAtual": "senhaErrada999" }""".formatted(email))
					.andExpect(status().isUnprocessableContent())
					.andExpect(jsonPath("$.campos[0].campo").value("senhaAtual"));
		}

		perfil(maria)
				.andExpect(jsonPath("$.nome").value("Maria da Silva"))
				.andExpect(jsonPath("$.email").value("maria@exemplo.com"));
	}

	@Test
	void senhaErradaAquiContaNoLimiteDoLogin() throws Exception {
		for (int i = 0; i < 4; i++) {
			alterarEmail(maria, "nova@exemplo.com", "senhaErrada999").andExpect(status().isUnprocessableContent());
		}
		alterarEmail(maria, "nova@exemplo.com", "senhaErrada999").andExpect(status().isTooManyRequests());
		login(mvc, "maria@exemplo.com", "senhaForte123").andExpect(status().isTooManyRequests());
	}

	@Test
	void salvarOProprioEmailDeNovoNaoEConflito() throws Exception {
		alterar(maria, "{ \"email\": \"maria@exemplo.com\" }").andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{ \"nome\": \"   \" }", "{ \"email\": \"\" }", "{ \"email\": \"sem-arroba\" }" })
	void alteracaoVaziaOuInvalidaDa400(String corpo) throws Exception {
		alterar(maria, corpo).andExpect(status().isBadRequest());
	}

	@Test
	void naoDaParaAlterarCpfNemContaPeloPerfil() throws Exception {
		alterar(maria, "{ \"nome\": \"Maria\", \"cpf\": \"00000000000\", \"conta\": \"000000-0\", \"saldo\": 999 }");

		perfil(maria)
				.andExpect(jsonPath("$.cpfMascarado").value(Normalizacao.mascararCpf(CPF_MARIA)))
				.andExpect(jsonPath("$.conta").value(maria.numeroConta()));
	}

	// ---------- telefone ----------

	@ParameterizedTest
	@CsvSource({ "(31) 99999-0000, 31999990000", "31999990000, 31999990000", "(31) 3333-4444, 3133334444" })
	void telefoneEGuardadoSoComDigitos(String digitado, String guardado) throws Exception {
		salvarTelefone(maria, digitado).andExpect(status().isOk()).andExpect(jsonPath("$.telefone").value(guardado));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "99999-0000", "(01) 99999-0000", "(52) 99999-0000", "(31) 89999-0000", "(31) 9999-000", "telefone" })
	void telefoneInvalidoDa400(String telefone) throws Exception {
		salvarTelefone(maria, telefone)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos", hasSize(1)))
				.andExpect(jsonPath("$.campos[0].campo").value("telefone"));
	}

	@Test
	void alterarEExcluirOTelefone() throws Exception {
		salvarTelefone(maria, "(31) 99999-0000");
		salvarTelefone(maria, "(11) 98888-7777").andExpect(jsonPath("$.telefone").value("11988887777"));

		chamar(mvc, DELETE, "/perfil/telefone", maria, null, null).andExpect(status().isNoContent());
		perfil(maria).andExpect(jsonPath("$.telefone").isEmpty());

		// Excluir de novo também funciona: o resultado pedido já é esse.
		chamar(mvc, DELETE, "/perfil/telefone", maria, null, null).andExpect(status().isNoContent());
	}

	// ---------- endereço ----------

	@Test
	void adicionarAlterarEExcluirOEndereco() throws Exception {
		salvarEndereco(maria, ENDERECO)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.endereco.cep").value("30535901"))
				.andExpect(jsonPath("$.endereco.complemento").value("Prédio 34"))
				.andExpect(jsonPath("$.endereco.uf").value("MG"));

		// O PUT troca o endereço inteiro: o complemento que não veio deixa de existir.
		salvarEndereco(maria, """
				{ "cep": "01310100", "logradouro": "Avenida Paulista", "numero": "S/N",
				  "bairro": "Bela Vista", "cidade": "São Paulo", "uf": "SP" }""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.endereco.cidade").value("São Paulo"))
				.andExpect(jsonPath("$.endereco.complemento").isEmpty());

		chamar(mvc, DELETE, "/perfil/endereco", maria, null, null).andExpect(status().isNoContent());
		perfil(maria).andExpect(jsonPath("$.endereco").isEmpty());
		chamar(mvc, DELETE, "/perfil/endereco", maria, null, null).andExpect(status().isNoContent());
	}

	@Test
	void enderecoInvalidoApontaCadaCampo() throws Exception {
		salvarEndereco(maria, """
				{ "cep": "123", "logradouro": " ", "numero": "", "bairro": "Centro", "cidade": "BH", "uf": "XX" }""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[*].campo").value(
						containsInAnyOrder("cep", "logradouro", "numero", "uf")));
	}

	@Test
	void oQueUmaPessoaSalvaNaoApareceNoPerfilDaOutra() throws Exception {
		salvarTelefone(maria, "(31) 99999-0000");
		salvarEndereco(maria, ENDERECO);

		perfil(joao)
				.andExpect(jsonPath("$.nome").value("João Souza"))
				.andExpect(jsonPath("$.telefone").isEmpty())
				.andExpect(jsonPath("$.endereco").isEmpty());
	}

	// ---------- meus dados ----------

	@Test
	void meusDadosTrazCadastroEHistoricoCompletoComoArquivo() throws Exception {
		// Um depósito de três anos antes: no extrato, o período máximo é de 1 ano; aqui, não há limite.
		relogio.fixarEmBrasilia("2023-12-18T14:00");
		depositar(mvc, maria, "deposito-antigo", "100.00").andExpect(status().isCreated());
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		transferir(mvc, maria, "transferencia-1", joao.numeroConta(), "30.00").andExpect(status().isCreated());
		salvarEndereco(maria, ENDERECO);

		String corpo = chamar(mvc, GET, "/perfil/meus-dados", maria, null, null)
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						containsString("filename=\"vintem-meus-dados.json\"")))
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
				.andExpect(jsonPath("$.cadastro.email").value("maria@exemplo.com"))
				.andExpect(jsonPath("$.cadastro.endereco.cidade").value("Belo Horizonte"))
				.andExpect(jsonPath("$.conta.saldo").value(70.00))
				.andExpect(jsonPath("$.lancamentos", hasSize(2)))
				.andExpect(jsonPath("$.lancamentos[0].descricao").value("Transferência enviada para João Souza"))
				.andExpect(jsonPath("$.lancamentos[1].descricao").value("Depósito"))
				.andReturn().getResponse().getContentAsString();

		assertThat(corpo).doesNotContain(CPF_MARIA).doesNotContain(CpfsDeTeste.formatar(CPF_MARIA))
				.doesNotContain("senha").doesNotContain("joao@exemplo.com");
	}

	// ---------- auxiliares ----------

	private ResultActions perfil(Sessao sessao) throws Exception {
		return chamar(mvc, GET, "/perfil", sessao, null, null);
	}

	private ResultActions alterar(Sessao sessao, String corpo) throws Exception {
		return chamar(mvc, PATCH, "/perfil", sessao, null, corpo);
	}

	private ResultActions alterarEmail(Sessao sessao, String email, String senhaAtual) throws Exception {
		return alterar(sessao, """
				{ "email": "%s", "senhaAtual": "%s" }""".formatted(email, senhaAtual));
	}

	private ResultActions salvarTelefone(Sessao sessao, String telefone) throws Exception {
		return chamar(mvc, PUT, "/perfil/telefone", sessao, null, "{ \"telefone\": \"" + telefone + "\" }");
	}

	private ResultActions salvarEndereco(Sessao sessao, String corpo) throws Exception {
		return chamar(mvc, PUT, "/perfil/endereco", sessao, null, corpo);
	}

}

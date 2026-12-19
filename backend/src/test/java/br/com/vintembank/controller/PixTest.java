package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.comprovante;
import static br.com.vintembank.RequisicoesDeTeste.consultarConta;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.extrato;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.util.Normalizacao;

/** Chaves Pix: cadastrar, excluir, buscar e transferir. */
@TesteDeIntegracao
@Transactional
class PixTest {

	private static final String CPF_JOAO = CpfsDeTeste.gerar(1501);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;

	@BeforeEach
	void prepararContas() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1500), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CPF_JOAO, "joao@exemplo.com");
		depositar(mvc, maria, "deposito-inicial", "1000.00").andExpect(status().isCreated());
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@ParameterizedTest
	@CsvSource({ "GET, /pix/chaves", "POST, /pix/chaves", "DELETE, /pix/chaves/1", "POST, /pix/consultas",
			"POST, /pix/transferencias" })
	void semTokenNenhumaRotaResponde(String metodo, String rota) throws Exception {
		chamar(mvc, HttpMethod.valueOf(metodo), rota, null, null, "{}").andExpect(status().isUnauthorized());
	}

	// ---------- cadastrar e excluir ----------

	@Test
	void oValorDaChaveVemSempreDoCadastro() throws Exception {
		telefone(joao, "(31) 99999-0000");

		cadastrarChave(joao, "EMAIL").andExpect(status().isCreated())
				.andExpect(jsonPath("$.valor").value("joao@exemplo.com"));
		cadastrarChave(joao, "TELEFONE").andExpect(jsonPath("$.valor").value("31999990000"));
		cadastrarChave(joao, "CPF").andExpect(jsonPath("$.valor").value(Normalizacao.mascararCpf(CPF_JOAO)));
		cadastrarChave(joao, "ALEATORIA").andExpect(jsonPath("$.valor").value(matchesPattern("[0-9a-f-]{36}")));

		String lista = chamar(mvc, GET, "/pix/chaves", joao, null, null)
				.andExpect(jsonPath("$", hasSize(4))).andReturn().getResponse().getContentAsString();
		assertThat(lista).doesNotContain(CPF_JOAO);
	}

	/** Se desse, Maria receberia o dinheiro que mandassem para o e-mail do João. */
	@Test
	void naoDaParaCadastrarOEmailDeOutraPessoa() throws Exception {
		chamar(mvc, POST, "/pix/chaves", maria, null, """
				{ "tipo": "EMAIL", "valor": "joao@exemplo.com", "chave": "joao@exemplo.com" }""")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.valor").value("maria@exemplo.com"));
	}

	@Test
	void chaveRepetidaDa409() throws Exception {
		cadastrarChave(joao, "EMAIL").andExpect(status().isCreated());
		cadastrarChave(joao, "EMAIL").andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Você já cadastrou esta chave."));

		// O mesmo telefone pode estar em dois perfis, mas só um pode usá-lo como chave.
		telefone(joao, "(31) 99999-0000");
		telefone(maria, "(31) 99999-0000");
		cadastrarChave(joao, "TELEFONE").andExpect(status().isCreated());
		cadastrarChave(maria, "TELEFONE").andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Esta chave já está cadastrada em outra conta."));
	}

	@Test
	void noMaximoCincoChaves() throws Exception {
		for (int i = 0; i < 5; i++) {
			cadastrarChave(joao, "ALEATORIA").andExpect(status().isCreated());
		}
		cadastrarChave(joao, "ALEATORIA").andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail")
						.value("Você já tem 5 chaves, o máximo por conta. Exclua uma para cadastrar outra."));
	}

	@Test
	void semTelefoneNoPerfilNaoHaChaveDeTelefone() throws Exception {
		cadastrarChave(joao, "TELEFONE").andExpect(status().isUnprocessableContent());
	}

	@Test
	void ninguemExcluiAChaveDeOutraPessoa() throws Exception {
		int id = idDe(cadastrarChave(joao, "EMAIL"));

		excluir(maria, id).andExpect(status().isNotFound());
		buscar(maria, "EMAIL", "joao@exemplo.com").andExpect(status().isOk());

		excluir(joao, id).andExpect(status().isNoContent());
		buscar(maria, "EMAIL", "joao@exemplo.com").andExpect(status().isNotFound());
	}

	@Test
	void emailETelefoneQueSaoChaveNaoMudamSemExcluirAChave() throws Exception {
		telefone(joao, "(31) 99999-0000");
		int email = idDe(cadastrarChave(joao, "EMAIL"));
		cadastrarChave(joao, "TELEFONE");
		String trocarEmail = "{ \"email\": \"novo@exemplo.com\", \"senhaAtual\": \"senhaForte123\" }";

		chamar(mvc, PATCH, "/perfil", joao, null, trocarEmail).andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Seu e-mail é uma chave Pix. Exclua a chave antes de mudar."));
		telefone(joao, "(11) 98888-7777").andExpect(status().isUnprocessableContent());
		chamar(mvc, DELETE, "/perfil/telefone", joao, null, null).andExpect(status().isUnprocessableContent());
		telefone(joao, "(31) 99999-0000").andExpect(status().isOk()); // o mesmo número não é mudança

		excluir(joao, email);
		chamar(mvc, PATCH, "/perfil", joao, null, trocarEmail).andExpect(status().isOk());
	}

	// ---------- buscar ----------

	@Test
	void aBuscaMostraQuemVaiReceberComOCpfMascarado() throws Exception {
		cadastrarChave(joao, "CPF");

		buscar(maria, "CPF", CpfsDeTeste.formatar(CPF_JOAO))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("João Souza"))
				.andExpect(jsonPath("$.conta").value(joao.numeroConta()))
				.andExpect(jsonPath("$.cpfMascarado").value(Normalizacao.mascararCpf(CPF_JOAO)));
	}

	@ParameterizedTest
	@CsvSource({ "CPF, 123", "EMAIL, sem-arroba", "TELEFONE, 9999-0000", "ALEATORIA, nao-e-uma-chave" })
	void chaveForaDoFormatoDa400(String tipo, String chave) throws Exception {
		buscar(maria, tipo, chave).andExpect(status().isBadRequest());
	}

	@Test
	void aPropriaChaveNaoServeComoDestino() throws Exception {
		cadastrarChave(maria, "EMAIL");

		buscar(maria, "EMAIL", "maria@exemplo.com").andExpect(status().isUnprocessableContent());
	}

	@Test
	void vinteBuscasSemResultadoBloqueiamAsProximasSoDessaPessoa() throws Exception {
		cadastrarChave(joao, "EMAIL");
		for (int i = 0; i < 30; i++) {
			buscar(maria, "EMAIL", "joao@exemplo.com").andExpect(status().isOk()); // achar não gasta
		}
		for (int i = 0; i < 20; i++) {
			buscar(maria, "EMAIL", "pessoa" + i + "@exemplo.com").andExpect(status().isNotFound());
		}

		buscar(maria, "EMAIL", "joao@exemplo.com").andExpect(status().isTooManyRequests())
				.andExpect(header().string(HttpHeaders.RETRY_AFTER, "3600"));
		buscar(joao, "EMAIL", "pessoa@exemplo.com").andExpect(status().isNotFound());
	}

	// ---------- transferir ----------

	@Test
	void pixMovimentaODinheiroEApareceComoPixNoExtratoDosDois() throws Exception {
		cadastrarChave(joao, "EMAIL");

		String resposta = pix(maria, "pix-00001", "EMAIL", " JOAO@exemplo.com ", joao.numeroConta(), "250.00")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.viaPix").value(true))
				.andExpect(jsonPath("$.comentario").value("Valeu!"))
				.andExpect(jsonPath("$.destino.nome").value("João Souza"))
				.andReturn().getResponse().getContentAsString();

		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(750.00));
		consultarConta(mvc, joao).andExpect(jsonPath("$.saldo").value(250.00));
		extrato(mvc, maria, "").andExpect(jsonPath("$.itens[0].descricao").value("Pix enviado para João Souza"));
		extrato(mvc, joao, "").andExpect(jsonPath("$.itens[0].descricao").value("Pix recebido de Maria da Silva"));
		comprovante(mvc, joao, JsonPath.read(resposta, "$.transacaoId")).andExpect(jsonPath("$.viaPix").value(true));
	}

	/** Maria confirmou "João Souza" na tela, mas a chave passou para a Ana antes de ela clicar em confirmar. */
	@Test
	void seAChaveMudouDeDonoODinheiroNaoVai() throws Exception {
		Sessao ana = cadastrarELogar(mvc, "Ana Lima", CpfsDeTeste.gerar(1502), "ana@exemplo.com");
		telefone(joao, "(31) 99999-0000");
		telefone(ana, "(31) 99999-0000");
		int doJoao = idDe(cadastrarChave(joao, "TELEFONE"));
		excluir(joao, doJoao);
		cadastrarChave(ana, "TELEFONE").andExpect(status().isCreated());

		pix(maria, "pix-00001", "TELEFONE", "31999990000", joao.numeroConta(), "250.00")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail")
						.value("Esta chave Pix mudou. Busque de novo e confira quem vai receber."));
		// Chave que não existe dá a mesma resposta: a rota de transferir não serve para descobrir chaves.
		pix(maria, "pix-00002", "EMAIL", "ninguem@exemplo.com", joao.numeroConta(), "250.00")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail")
						.value("Esta chave Pix mudou. Busque de novo e confira quem vai receber."));

		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(1000.00));
	}

	@Test
	void repetirUmPixDevolveOComprovanteMesmoComAChaveJaExcluida() throws Exception {
		int id = idDe(cadastrarChave(joao, "EMAIL"));
		pix(maria, "pix-00001", "EMAIL", "joao@exemplo.com", joao.numeroConta(), "250.00")
				.andExpect(status().isCreated());
		excluir(joao, id);

		pix(maria, "pix-00001", "EMAIL", "joao@exemplo.com", joao.numeroConta(), "250.00")
				.andExpect(status().isCreated())
				.andExpect(header().string("Idempotent-Replayed", "true"));

		consultarConta(mvc, maria).andExpect(jsonPath("$.saldo").value(750.00));
	}

	// ---------- LGPD ----------

	@Test
	void meusDadosIncluiAsChavesEEncerrarAContaAsLibera() throws Exception {
		telefone(joao, "(31) 99999-0000");
		telefone(maria, "(31) 99999-0000");
		cadastrarChave(joao, "TELEFONE");
		chamar(mvc, GET, "/perfil/meus-dados", joao, null, null)
				.andExpect(jsonPath("$.chavesPix[0].valor").value("31999990000"));

		encerrarConta(mvc, joao, "senhaForte123").andExpect(status().isNoContent());

		cadastrarChave(maria, "TELEFONE").andExpect(status().isCreated());
		cadastrarChave(joao, "ALEATORIA").andExpect(status().isForbidden());
	}

	// ---------- auxiliares ----------

	private ResultActions cadastrarChave(Sessao sessao, String tipo) throws Exception {
		return chamar(mvc, POST, "/pix/chaves", sessao, null, "{ \"tipo\": \"" + tipo + "\" }");
	}

	private ResultActions excluir(Sessao sessao, int id) throws Exception {
		return chamar(mvc, DELETE, "/pix/chaves/" + id, sessao, null, null);
	}

	private ResultActions buscar(Sessao sessao, String tipo, String chave) throws Exception {
		return chamar(mvc, POST, "/pix/consultas", sessao, null, """
				{ "tipo": "%s", "chave": "%s" }""".formatted(tipo, chave));
	}

	private ResultActions telefone(Sessao sessao, String telefone) throws Exception {
		return chamar(mvc, PUT, "/perfil/telefone", sessao, null, "{ \"telefone\": \"" + telefone + "\" }");
	}

	private ResultActions pix(Sessao sessao, String idempotencia, String tipo, String chave, String conta,
			String valor) throws Exception {
		return mvc.perform(post("/pix/transferencias")
				.header(HttpHeaders.AUTHORIZATION, sessao.bearer())
				.header("Idempotency-Key", idempotencia)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{ "tipo": "%s", "chave": "%s", "contaConfirmada": "%s", "valor": %s, "comentario": "Valeu!" }"""
						.formatted(tipo, chave, conta, valor)));
	}

	private static int idDe(ResultActions resposta) throws Exception {
		return JsonPath.read(resposta.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
				"$.id");
	}

}

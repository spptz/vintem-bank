package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.SENHA_PADRAO;
import static br.com.vintembank.RequisicoesDeTeste.alterarSenha;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.service.NotificacaoService;

/** Os avisos do sininho: quando nascem, quem vê e quando somem. */
@TesteDeIntegracao
@Transactional
class NotificacaoTest {

	private static final String CHROME_NO_WINDOWS =
			"Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/149.0.0.0 Safari/537.36";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	@Autowired
	private NotificacaoService notificacoes;

	private Sessao maria;
	private Sessao joao;

	@BeforeEach
	void prepararContas() throws Exception {
		em("2026-12-10T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1800), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1801), "joao@exemplo.com");
		depositar(mvc, maria, "deposito-1", "500.00").andExpect(status().isCreated());
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	// ---------- dinheiro ----------

	@Test
	void avisaQuemRecebeuENaoQuemEnviou() throws Exception {
		int transacaoId = enviar("envio-0001", "50.00");

		listar(joao)
				.andExpect(jsonPath("$.naoLidas").value(1))
				.andExpect(jsonPath("$.itens", hasSize(1)))
				.andExpect(jsonPath("$.itens[0].tipo").value("DINHEIRO_RECEBIDO"))
				.andExpect(jsonPath("$.itens[0].titulo").value("Transferência recebida"))
				.andExpect(jsonPath("$.itens[0].mensagem").value("De Maria da Silva"))
				.andExpect(jsonPath("$.itens[0].valor").value(50.00))
				.andExpect(jsonPath("$.itens[0].lida").value(false))
				.andExpect(jsonPath("$.itens[0].seguranca").value(false))
				.andExpect(jsonPath("$.itens[0].transacaoId").value(transacaoId));
		// Nem o próprio depósito nem o envio avisam quem os fez: a pessoa acabou de vê-los na tela.
		listar(maria).andExpect(jsonPath("$.itens").value(empty()));
	}

	@Test
	void noPixOTituloDizPix() throws Exception {
		chamar(mvc, POST, "/pix/chaves", joao, null, "{ \"tipo\": \"EMAIL\" }").andExpect(status().isCreated());
		mvc.perform(post("/pix/transferencias").header(HttpHeaders.AUTHORIZATION, maria.bearer())
				.header("Idempotency-Key", "pix-00001").contentType(MediaType.APPLICATION_JSON).content("""
						{ "tipo": "EMAIL", "chave": "joao@exemplo.com", "contaConfirmada": "%s", "valor": 20.00 }"""
						.formatted(joao.numeroConta())))
				.andExpect(status().isCreated());

		listar(joao).andExpect(jsonPath("$.itens[0].titulo").value("Pix recebido"));
	}

	@Test
	void repetirOMesmoEnvioNaoAvisaDeNovo() throws Exception {
		enviar("envio-0001", "50.00");
		enviar("envio-0001", "50.00");

		listar(joao).andExpect(jsonPath("$.itens", hasSize(1)));
	}

	@Test
	void transferenciaRecusadaNaoAvisa() throws Exception {
		transferir(mvc, maria, "envio-0001", joao.numeroConta(), "500.01").andExpect(status().isUnprocessableContent());

		listar(joao).andExpect(jsonPath("$.itens").value(empty()));
	}

	// ---------- segurança ----------

	@Test
	void avisaDeNovoLoginComOAparelho() throws Exception {
		mvc.perform(post("/auth/login").header(HttpHeaders.USER_AGENT, CHROME_NO_WINDOWS)
				.contentType(MediaType.APPLICATION_JSON).content("""
						{ "identificador": "maria@exemplo.com", "senha": "%s" }""".formatted(SENHA_PADRAO)))
				.andExpect(status().isOk());
		em("2026-12-10T14:05");
		login(mvc, "maria@exemplo.com", SENHA_PADRAO).andExpect(status().isOk()); // sem User-Agent
		login(mvc, "maria@exemplo.com", "senhaErrada1").andExpect(status().isUnauthorized()); // não entrou

		listar(maria)
				.andExpect(jsonPath("$.itens[*].tipo").value(contains("NOVO_LOGIN", "NOVO_LOGIN")))
				.andExpect(jsonPath("$.itens[*].mensagem").value(
						contains("Aparelho não identificado", "Chrome no Windows")))
				.andExpect(jsonPath("$.itens[*].seguranca").value(contains(true, true)));
	}

	@Test
	void avisaTrocaDeSenhaEDeEmail() throws Exception {
		alterarSenha(mvc, maria, null, SENHA_PADRAO, "outraSenha456").andExpect(status().is2xxSuccessful());
		em("2026-12-10T14:05");
		chamar(mvc, PATCH, "/perfil", maria, null, """
				{ "email": "nova@exemplo.com", "senhaAtual": "outraSenha456" }""").andExpect(status().isOk());
		// Só o nome: não é assunto de segurança.
		chamar(mvc, PATCH, "/perfil", maria, null, "{ \"nome\": \"Maria Silva\" }").andExpect(status().isOk());

		listar(maria).andExpect(jsonPath("$.itens[*].tipo").value(contains("EMAIL_ALTERADO", "SENHA_ALTERADA")));
	}

	@Test
	void avisaChavePixCadastradaEExcluida() throws Exception {
		String chave = chamar(mvc, POST, "/pix/chaves", maria, null, "{ \"tipo\": \"CPF\" }")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		em("2026-12-10T14:05");
		chamar(mvc, DELETE, "/pix/chaves/" + JsonPath.read(chave, "$.id"), maria, null, null)
				.andExpect(status().isNoContent());

		listar(maria)
				.andExpect(jsonPath("$.itens[*].tipo").value(contains("CHAVE_PIX_EXCLUIDA", "CHAVE_PIX_CADASTRADA")))
				.andExpect(jsonPath("$.itens[0].mensagem").value("Tipo: CPF."));
	}

	// ---------- aumento de limite ----------

	@Test
	void oAumentoAvisaNoPedidoENaHoraDeValer() throws Exception {
		mudarLimite("30000.00");

		listar(maria)
				.andExpect(jsonPath("$.naoLidas").value(1))
				.andExpect(jsonPath("$.itens[*].tipo").value(contains("AUMENTO_DE_LIMITE_PEDIDO")))
				.andExpect(jsonPath("$.itens[0].mensagem").value("O novo limite diário começa a valer em 11/12 às 14:00."))
				.andExpect(jsonPath("$.itens[0].valor").value(30000.00));

		em("2026-12-11T13:59");
		naoLidas(maria, 1);
		em("2026-12-11T14:00");
		naoLidas(maria, 2);
		listar(maria).andExpect(jsonPath("$.itens[0].tipo").value("LIMITE_AUMENTADO"));
	}

	@Test
	void cancelarOAumentoCancelaOAviso() throws Exception {
		mudarLimite("30000.00");
		mudarLimite("10000.00"); // diminuir cancela o aumento, e não avisa: é sempre mais seguro

		em("2026-12-12T14:00");
		listar(maria).andExpect(jsonPath("$.itens[*].tipo").value(contains("AUMENTO_DE_LIMITE_PEDIDO")));
	}

	@Test
	void pedirOutroAumentoAdiaOAviso() throws Exception {
		mudarLimite("30000.00");
		em("2026-12-10T20:00");
		mudarLimite("40000.00");

		em("2026-12-11T14:00"); // quando valeria o primeiro
		naoLidas(maria, 2);
		em("2026-12-11T20:00");
		listar(maria)
				.andExpect(jsonPath("$.itens[0].tipo").value("LIMITE_AUMENTADO"))
				.andExpect(jsonPath("$.itens[0].valor").value(40000.00))
				.andExpect(jsonPath("$.itens", hasSize(3)));
	}

	/** Um aumento que já está valendo já foi anunciado: mudar o limite depois não apaga o aviso antigo. */
	@Test
	void oAvisoQueJaApareceuNaoSome() throws Exception {
		mudarLimite("30000.00");
		em("2026-12-12T14:00");
		mudarLimite("5000.00");

		listar(maria).andExpect(jsonPath("$.itens", hasSize(2)));
	}

	// ---------- ler e marcar ----------

	@Test
	void marcaComoLidasSoAteOAvisoVisto() throws Exception {
		enviar("envio-0001", "10.00");
		int vista = JsonPath.read(corpo(listar(joao)), "$.itens[0].id");
		enviar("envio-0002", "20.00"); // chegou depois de a pessoa abrir a lista

		chamar(mvc, PUT, "/notificacoes/lidas", joao, null, "{ \"ate\": " + vista + " }")
				.andExpect(status().isNoContent());

		listar(joao)
				.andExpect(jsonPath("$.naoLidas").value(1))
				.andExpect(jsonPath("$.itens[*].lida").value(contains(false, true)));
	}

	@Test
	void ninguemMarcaOAvisoDeOutraPessoa() throws Exception {
		enviar("envio-0001", "10.00");

		chamar(mvc, PUT, "/notificacoes/lidas", maria, null, "{ \"ate\": 999999999 }").andExpect(status().isNoContent());

		naoLidas(joao, 1);
	}

	@Test
	void vemDeVinteEmVinte() throws Exception {
		for (int i = 0; i < 21; i++) {
			enviar("envio-" + (1000 + i), "1.00");
		}

		listar(joao)
				.andExpect(jsonPath("$.itens", hasSize(20)))
				.andExpect(jsonPath("$.totalPaginas").value(2))
				.andExpect(jsonPath("$.naoLidas").value(21));
		chamar(mvc, GET, "/notificacoes?pagina=2", joao, null, null).andExpect(jsonPath("$.itens", hasSize(1)));
		chamar(mvc, GET, "/notificacoes?pagina=0", joao, null, null).andExpect(status().isBadRequest());
	}

	@Test
	void semTokenNaoResponde() throws Exception {
		chamar(mvc, GET, "/notificacoes", null, null, null).andExpect(status().isUnauthorized());
		chamar(mvc, GET, "/notificacoes/nao-lidas", null, null, null).andExpect(status().isUnauthorized());
		chamar(mvc, PUT, "/notificacoes/lidas", null, null, "{ \"ate\": 1 }").andExpect(status().isUnauthorized());
	}

	// ---------- apagar ----------

	@Test
	void aLimpezaApagaSoAsDeMaisDeNoventaDias() throws Exception {
		enviar("envio-0001", "10.00");
		em("2027-03-09T14:00"); // 89 dias depois
		enviar("envio-0002", "20.00");
		notificacoes.apagarAntigas();
		listar(joao).andExpect(jsonPath("$.itens", hasSize(2)));

		em("2027-03-10T14:01");
		notificacoes.apagarAntigas();

		listar(joao)
				.andExpect(jsonPath("$.itens", hasSize(1)))
				.andExpect(jsonPath("$.itens[0].valor").value(20.00));
		// O dinheiro não some do extrato: só o aviso.
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM transacao WHERE chave_idempotencia = 'envio-0001'",
				Integer.class)).isOne();
	}

	@Test
	void encerrarAContaApagaOsAvisos() throws Exception {
		mudarLimite("30000.00"); // um aviso visível e um com data no futuro
		transferir(mvc, maria, "envio-0001", joao.numeroConta(), "500.00").andExpect(status().isCreated());

		encerrarConta(mvc, maria, SENHA_PADRAO).andExpect(status().is2xxSuccessful());

		assertThat(jdbc.queryForObject("""
				SELECT COUNT(*) FROM notificacao n JOIN conta c ON c.id = n.conta_id WHERE c.numero = ?""",
				Integer.class, maria.numeroConta())).isZero();
		// O João continua com o dele, com o nome de quem enviou.
		listar(joao).andExpect(jsonPath("$.itens[0].mensagem").value("De Maria da Silva"));
	}

	// ---------- auxiliares ----------

	private void em(String dataHora) {
		relogio.fixarEmBrasilia(dataHora);
	}

	/** Da Maria para o João; devolve o id da transação. */
	private int enviar(String chave, String valor) throws Exception {
		return JsonPath.read(corpo(transferir(mvc, maria, chave, joao.numeroConta(), valor)
				.andExpect(status().isCreated())), "$.transacaoId");
	}

	private void mudarLimite(String valor) throws Exception {
		chamar(mvc, PUT, "/limites/diario", maria, null, """
				{ "valor": %s, "senhaAtual": "%s" }""".formatted(valor, SENHA_PADRAO)).andExpect(status().isOk());
	}

	private ResultActions listar(Sessao sessao) throws Exception {
		return chamar(mvc, GET, "/notificacoes", sessao, null, null).andExpect(status().isOk());
	}

	private void naoLidas(Sessao sessao, int quantidade) throws Exception {
		chamar(mvc, GET, "/notificacoes/nao-lidas", sessao, null, null)
				.andExpect(status().isOk()).andExpect(jsonPath("$.quantidade").value(quantidade));
	}

	private static String corpo(ResultActions resposta) throws Exception {
		return resposta.andReturn().getResponse().getContentAsString();
	}

}

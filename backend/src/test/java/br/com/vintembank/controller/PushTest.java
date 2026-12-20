package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.SENHA_PADRAO;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.push.ChavesEc;
import br.com.vintembank.push.DecifrarWebPush;
import br.com.vintembank.service.PushService;

/**
 * De ponta a ponta: uma transferência acontece, e um serviço de push falso (no lugar da Apple) recebe a
 * mensagem cifrada, que o teste abre como o celular abriria.
 *
 * Não é @Transactional: o push só sai depois que a transação é confirmada, e num teste que desfaz tudo no fim
 * ela nunca seria.
 */
@TesteDeIntegracao
class PushTest {

	private static final String EMAIL_MARIA = "push-maria@exemplo.com";
	private static final String EMAIL_JOAO = "push-joao@exemplo.com";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	@Autowired
	private PushService push;

	/** O serviço de push falso e o que chegou nele. */
	private HttpServer servico;
	private final LinkedBlockingQueue<Recebido> recebidos = new LinkedBlockingQueue<>();

	private record Recebido(String caminho, Headers cabecalhos, byte[] corpo) {
	}

	/** O "celular" do João: o par de chaves e o segredo que o navegador criaria. */
	private KeyPair aparelho;
	private byte[] segredo;

	private Sessao maria;
	private Sessao joao;
	private int operacao;

	@BeforeEach
	void preparar() throws Exception {
		servico = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		servico.createContext("/push/", troca -> {
			recebidos.add(new Recebido(troca.getRequestURI().getPath(), troca.getRequestHeaders(),
					troca.getRequestBody().readAllBytes()));
			troca.sendResponseHeaders(troca.getRequestURI().getPath().contains("expirada") ? 410 : 201, -1);
			troca.close();
		});
		servico.start();

		KeyPairGenerator gerador = KeyPairGenerator.getInstance("EC");
		gerador.initialize(new ECGenParameterSpec("secp256r1"));
		aparelho = gerador.generateKeyPair();
		segredo = new byte[16];
		new SecureRandom().nextBytes(segredo);

		relogio.fixarEmBrasilia("2026-12-10T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1900), EMAIL_MARIA);
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1901), EMAIL_JOAO);
		depositar(mvc, maria, "push-deposito", "500.00").andExpect(status().isCreated());
	}

	@AfterEach
	void limpar() {
		servico.stop(0);
		relogio.voltarAoNormal();
		LimpezaDeTeste.apagarUsuarios(jdbc, EMAIL_MARIA, EMAIL_JOAO);
	}

	@Test
	void oDinheiroQueChegaApareceNoCelularCifradoEAssinado() throws Exception {
		inscrever(joao, "celular").andExpect(status().isCreated());

		int transacaoId = JsonPath.read(enviar("50.00"), "$.transacaoId");

		Recebido recebido = proximo();
		assertThat(recebido.caminho()).isEqualTo("/push/celular");
		assertThat(recebido.cabecalhos().getFirst("Content-Encoding")).isEqualTo("aes128gcm");
		assertThat(recebido.cabecalhos().getFirst("TTL")).isEqualTo("86400");
		assertThat(recebido.cabecalhos().getFirst("Authorization"))
				.startsWith("vapid t=").endsWith(", k=" + chavePublicaDoServidor());

		String mensagem = abrir(recebido);
		assertThat((String) JsonPath.read(mensagem, "$.titulo")).isEqualTo("Transferência recebida");
		assertThat((String) JsonPath.read(mensagem, "$.corpo")).isEqualTo("Você recebeu R$ 50,00 de Maria da Silva.");
		assertThat((String) JsonPath.read(mensagem, "$.url")).isEqualTo("/comprovantes/" + transacaoId);
		// Quem enviou não tem aparelho inscrito, e o envio não avisa quem o fez.
		assertThat(recebidos.poll(500, TimeUnit.MILLISECONDS)).isNull();
	}

	@Test
	void transferenciaRecusadaNaoChegaNoCelular() throws Exception {
		inscrever(joao, "celular").andExpect(status().isCreated());

		transferir(mvc, maria, "push-recusada", joao.numeroConta(), "999.00").andExpect(status().isUnprocessableContent());

		assertThat(recebidos.poll(1500, TimeUnit.MILLISECONDS)).isNull();
	}

	@Test
	void oAumentoDeLimiteChegaNoPedidoEDeNovoNaHoraDeValer() throws Exception {
		inscrever(joao, "celular").andExpect(status().isCreated());
		chamar(mvc, PUT, "/limites/diario", joao, null, """
				{ "valor": 30000.00, "senhaAtual": "%s" }""".formatted(SENHA_PADRAO)).andExpect(status().isOk());

		assertThat((String) JsonPath.read(abrir(proximo()), "$.corpo"))
				.isEqualTo("Novo limite de R$ 30.000,00 a partir de 11/12 às 14:00. Não foi você? Abra o app.");

		push.enviarPendentes(); // antes da hora: nada
		assertThat(recebidos.poll(300, TimeUnit.MILLISECONDS)).isNull();

		relogio.fixarEmBrasilia("2026-12-11T14:00:30");
		push.enviarPendentes(); // a rodada de cada minuto
		assertThat((String) JsonPath.read(abrir(proximo()), "$.corpo"))
				.isEqualTo("Seu limite diário agora é de R$ 30.000,00.");
	}

	@Test
	void aparelhoQueNaoExisteMaisSaiDaLista() throws Exception {
		inscrever(joao, "expirada").andExpect(status().isCreated());

		enviar("10.00");
		proximo();

		esperarAte(() -> inscritos(joao) == 0);
	}

	@Test
	void desligarNoAparelhoParaDeEnviar() throws Exception {
		inscrever(joao, "celular").andExpect(status().isCreated());
		chamar(mvc, DELETE, "/push/inscricoes", joao, null, "{ \"endpoint\": \"%s\" }".formatted(endereco("celular")))
				.andExpect(status().isNoContent());

		enviar("10.00");

		assertThat(recebidos.poll(1500, TimeUnit.MILLISECONDS)).isNull();
	}

	/** Alguém saiu sem desligar, e outra pessoa entrou no mesmo navegador: os avisos passam a ser da nova. */
	@Test
	void oMesmoAparelhoEmOutraContaMudaDeDono() throws Exception {
		inscrever(maria, "celular").andExpect(status().isCreated());
		inscrever(joao, "celular").andExpect(status().isCreated());

		assertThat(inscritos(maria)).isZero();
		assertThat(inscritos(joao)).isOne();
	}

	@Test
	void guardaNoMaximoDezAparelhos() throws Exception {
		for (int i = 0; i < 12; i++) {
			relogio.fixarEmBrasilia("2026-12-10T14:%02d".formatted(i));
			inscrever(joao, "aparelho-" + i).andExpect(status().isCreated());
		}

		assertThat(jdbc.queryForList("""
				SELECT i.endpoint FROM inscricao_push i JOIN conta c ON c.id = i.conta_id WHERE c.numero = ?
				ORDER BY i.endpoint""", String.class, joao.numeroConta()))
				.hasSize(10).noneMatch(e -> e.endsWith("/aparelho-0") || e.endsWith("/aparelho-1"));
	}

	@Test
	void recusaEnderecoQueNaoEDeServicoDePush() throws Exception {
		chamar(mvc, POST, "/push/inscricoes", joao, null, corpo("https://exemplo.com/roubo", chave(), auth()))
				.andExpect(status().isBadRequest());
		chamar(mvc, POST, "/push/inscricoes", joao, null, corpo("nao e url", chave(), auth()))
				.andExpect(status().isBadRequest());
		chamar(mvc, POST, "/push/inscricoes", joao, null, corpo(endereco("x"), "AAAA", auth()))
				.andExpect(status().isBadRequest());
		chamar(mvc, POST, "/push/inscricoes", joao, null, corpo(endereco("x"), chave(), "AAAA"))
				.andExpect(status().isBadRequest());
		chamar(mvc, POST, "/push/inscricoes", null, null, corpo(endereco("x"), chave(), auth()))
				.andExpect(status().isUnauthorized());
		assertThat(inscritos(joao)).isZero();
	}

	@Test
	void entregaAChavePublicaParaONavegador() throws Exception {
		chamar(mvc, GET, "/push/chave-publica", joao, null, null)
				.andExpect(status().isOk()).andExpect(jsonPath("$.chave").value(chavePublicaDoServidor()));
	}

	@Test
	void encerrarAContaDesligaTodosOsAparelhos() throws Exception {
		inscrever(maria, "celular").andExpect(status().isCreated());
		transferir(mvc, maria, "push-zerar", joao.numeroConta(), "500.00").andExpect(status().isCreated());

		encerrarConta(mvc, maria, SENHA_PADRAO).andExpect(status().is2xxSuccessful());

		assertThat(inscritos(maria)).isZero();
	}

	// ---------- auxiliares ----------

	private String endereco(String nome) {
		return "http://localhost:" + servico.getAddress().getPort() + "/push/" + nome;
	}

	private org.springframework.test.web.servlet.ResultActions inscrever(Sessao sessao, String nome) throws Exception {
		return chamar(mvc, POST, "/push/inscricoes", sessao, null, corpo(endereco(nome), chave(), auth()));
	}

	private static String corpo(String endpoint, String p256dh, String auth) {
		return """
				{ "endpoint": "%s", "keys": { "p256dh": "%s", "auth": "%s" } }""".formatted(endpoint, p256dh, auth);
	}

	private String chave() {
		return base64(ChavesEc.emBytes((ECPublicKey) aparelho.getPublic()));
	}

	private String auth() {
		return base64(segredo);
	}

	private String enviar(String valor) throws Exception {
		return transferir(mvc, maria, "push-envio-" + operacao++, joao.numeroConta(), valor)
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
	}

	private Recebido proximo() throws InterruptedException {
		Recebido recebido = recebidos.poll(10, TimeUnit.SECONDS);
		assertThat(recebido).as("o serviço de push recebeu o aviso").isNotNull();
		return recebido;
	}

	private String abrir(Recebido recebido) throws Exception {
		return new String(DecifrarWebPush.decifrar(recebido.corpo(), (ECPrivateKey) aparelho.getPrivate(),
				ChavesEc.emBytes((ECPublicKey) aparelho.getPublic()), segredo), StandardCharsets.UTF_8);
	}

	private int inscritos(Sessao sessao) {
		return jdbc.queryForObject("""
				SELECT COUNT(*) FROM inscricao_push i JOIN conta c ON c.id = i.conta_id WHERE c.numero = ?""",
				Integer.class, sessao.numeroConta());
	}

	private String chavePublicaDoServidor() {
		return "BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8";
	}

	private static void esperarAte(java.util.function.BooleanSupplier condicao) throws InterruptedException {
		long limite = System.nanoTime() + Duration.ofSeconds(5).toNanos();
		while (!condicao.getAsBoolean()) {
			assertThat(System.nanoTime()).as("a condição demorou demais").isLessThan(limite);
			Thread.sleep(50);
		}
	}

	private static String base64(byte[] bytes) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

}

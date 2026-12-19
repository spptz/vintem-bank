package br.com.vintembank;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.Cookie;

/** Atalhos para montar as requisições da API nos testes. */
public final class RequisicoesDeTeste {

	public static final String SENHA_PADRAO = "senhaForte123";

	private RequisicoesDeTeste() {
	}

	/** O que um teste precisa para agir como um usuário logado. */
	public record Sessao(String token, long usuarioId, String numeroConta) {

		public String bearer() {
			return "Bearer " + token;
		}

	}

	public static ResultActions cadastrar(MockMvc mvc, String nome, String cpf, String email, String senha)
			throws Exception {
		String corpo = """
				{ "nome": "%s", "cpf": "%s", "email": "%s", "senha": "%s" }
				""".formatted(nome, cpf, email, senha);
		return mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(corpo));
	}

	/** Cadastra com a senha padrão e devolve o token, o id e o número da conta. */
	public static Sessao cadastrarELogar(MockMvc mvc, String nome, String cpf, String email) throws Exception {
		String resposta = cadastrar(mvc, nome, cpf, email, SENHA_PADRAO)
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		Number usuarioId = JsonPath.read(resposta, "$.usuario.id");
		return new Sessao(JsonPath.read(resposta, "$.token"), usuarioId.longValue(),
				JsonPath.read(resposta, "$.conta.numero"));
	}

	public static ResultActions login(MockMvc mvc, String identificador, String senha) throws Exception {
		String corpo = """
				{ "identificador": "%s", "senha": "%s" }
				""".formatted(identificador, senha);
		return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo));
	}

	/** O valor do cookie de sessão (refresh token) que veio numa resposta, ou null. */
	public static String cookieDeSessao(ResultActions resposta) {
		for (String cookie : resposta.andReturn().getResponse().getHeaders(HttpHeaders.SET_COOKIE)) {
			if (cookie.startsWith("vintem_refresh=")) {
				String valor = cookie.substring("vintem_refresh=".length(), cookie.indexOf(';'));
				return valor.isEmpty() ? null : valor;
			}
		}
		return null;
	}

	/** POST /auth/refresh, enviando o refresh token como cookie (null: sem cookie). */
	public static ResultActions renovar(MockMvc mvc, String refreshToken) throws Exception {
		MockHttpServletRequestBuilder requisicao = post("/auth/refresh");
		if (refreshToken != null) {
			requisicao.cookie(new Cookie("vintem_refresh", refreshToken));
		}
		return mvc.perform(requisicao);
	}

	/** POST /auth/logout, enviando o refresh token como cookie (null: sem cookie). */
	public static ResultActions sair(MockMvc mvc, String refreshToken) throws Exception {
		MockHttpServletRequestBuilder requisicao = post("/auth/logout");
		if (refreshToken != null) {
			requisicao.cookie(new Cookie("vintem_refresh", refreshToken));
		}
		return mvc.perform(requisicao);
	}

	/**
	 * Uma requisição autenticada qualquer, para as rotas de perfil e segurança.
	 *
	 * @param sessao       null para não enviar o token de acesso
	 * @param refreshToken o cookie de sessão; null para não enviar
	 * @param corpo        JSON; null para requisição sem corpo
	 */
	public static ResultActions chamar(MockMvc mvc, HttpMethod metodo, String rota, Sessao sessao,
			String refreshToken, String corpo) throws Exception {
		MockHttpServletRequestBuilder requisicao = request(metodo, rota);
		if (sessao != null) {
			requisicao.header(HttpHeaders.AUTHORIZATION, sessao.bearer());
		}
		if (refreshToken != null) {
			requisicao.cookie(new Cookie("vintem_refresh", refreshToken));
		}
		if (corpo != null) {
			requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
		}
		return mvc.perform(requisicao);
	}

	public static ResultActions alterarSenha(MockMvc mvc, Sessao sessao, String refreshToken, String atual,
			String nova) throws Exception {
		return chamar(mvc, HttpMethod.POST, "/auth/senha", sessao, refreshToken, """
				{ "senhaAtual": "%s", "novaSenha": "%s" }""".formatted(atual, nova));
	}

	public static ResultActions encerrarOutrasSessoes(MockMvc mvc, Sessao sessao, String refreshToken)
			throws Exception {
		return chamar(mvc, HttpMethod.POST, "/auth/sessoes/encerrar-outras", sessao, refreshToken, null);
	}

	public static ResultActions encerrarConta(MockMvc mvc, Sessao sessao, String senha) throws Exception {
		return chamar(mvc, HttpMethod.POST, "/auth/encerrar-conta", sessao, null, """
				{ "senha": "%s" }""".formatted(senha));
	}

	public static ResultActions consultarConta(MockMvc mvc, Sessao sessao) throws Exception {
		return mvc.perform(get("/conta").header(HttpHeaders.AUTHORIZATION, sessao.bearer()));
	}

	/**
	 * @param chave Idempotency-Key; null para não enviar o cabeçalho
	 * @param valor o valor como aparece no JSON, por exemplo "150.00"
	 */
	public static ResultActions depositar(MockMvc mvc, Sessao sessao, String chave, String valor) throws Exception {
		MockHttpServletRequestBuilder requisicao = post("/depositos")
				.header(HttpHeaders.AUTHORIZATION, sessao.bearer())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{ \"valor\": " + valor + " }");
		if (chave != null) {
			requisicao.header("Idempotency-Key", chave);
		}
		return mvc.perform(requisicao);
	}

	/**
	 * @param chave        Idempotency-Key; null para não enviar o cabeçalho
	 * @param contaDestino número da conta, por exemplo "482913-1"
	 * @param valor        o valor como aparece no JSON, por exemplo "250.00"
	 */
	public static ResultActions transferir(MockMvc mvc, Sessao sessao, String chave, String contaDestino,
			String valor) throws Exception {
		MockHttpServletRequestBuilder requisicao = post("/transferencias")
				.header(HttpHeaders.AUTHORIZATION, sessao.bearer())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{ \"contaDestino\": \"" + contaDestino + "\", \"valor\": " + valor + " }");
		if (chave != null) {
			requisicao.header("Idempotency-Key", chave);
		}
		return mvc.perform(requisicao);
	}

	/** Igual a transferir, com um comentário. */
	public static ResultActions transferirComentando(MockMvc mvc, Sessao sessao, String chave, String contaDestino,
			String valor, String comentarioEmJson) throws Exception {
		return mvc.perform(post("/transferencias")
				.header(HttpHeaders.AUTHORIZATION, sessao.bearer())
				.header("Idempotency-Key", chave)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{ \"contaDestino\": \"" + contaDestino + "\", \"valor\": " + valor
						+ ", \"comentario\": \"" + comentarioEmJson + "\" }"));
	}

	public static ResultActions buscarDestinatario(MockMvc mvc, Sessao sessao, String numero) throws Exception {
		return mvc.perform(get("/contas/" + numero).header(HttpHeaders.AUTHORIZATION, sessao.bearer()));
	}

	/** @param parametros a query string sem o "?", por exemplo "inicio=2026-12-01&tamanho=5" (ou "") */
	public static ResultActions extrato(MockMvc mvc, Sessao sessao, String parametros) throws Exception {
		String url = parametros.isEmpty() ? "/extrato" : "/extrato?" + parametros;
		return mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, sessao.bearer()));
	}

	public static ResultActions comprovante(MockMvc mvc, Sessao sessao, Object transacaoId) throws Exception {
		return mvc.perform(get("/transacoes/" + transacaoId).header(HttpHeaders.AUTHORIZATION, sessao.bearer()));
	}

}

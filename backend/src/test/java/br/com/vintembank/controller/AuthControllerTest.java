package br.com.vintembank.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import jakarta.persistence.EntityManager;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.service.GeradorNumeroConta;
import br.com.vintembank.util.Normalizacao;

/**
 * Testa cadastro, login e a proteção das rotas fazendo requisições HTTP de verdade (MockMvc)
 * contra a aplicação inteira e um MySQL real. Cada teste é desfeito no fim (@Transactional).
 */
@TesteDeIntegracao
@Transactional
class AuthControllerTest {

	private static final String SENHA = "senhaForte123";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private EntityManager entityManager;

	// ---------- cadastro ----------

	@Test
	void cadastroCriaUsuarioEContaEJaDevolveOToken() throws Exception {
		String cpf = CpfsDeTeste.gerar(1);

		cadastrar("Maria da Silva", CpfsDeTeste.formatar(cpf), "  Maria@Exemplo.COM ", SENHA)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.tipo").value("Bearer"))
				.andExpect(jsonPath("$.expiraEm").isNotEmpty())
				.andExpect(jsonPath("$.usuario.nome").value("Maria da Silva"))
				.andExpect(jsonPath("$.usuario.email").value("maria@exemplo.com"))
				.andExpect(jsonPath("$.usuario.cpfMascarado").value(Normalizacao.mascararCpf(cpf)))
				.andExpect(jsonPath("$.conta.numero").value(matchesPattern("\\d{6}-\\d")))
				.andExpect(jsonPath("$.conta.saldo").value(0.0))
				.andExpect(jsonPath("$.conta.status").value("ATIVA"))
				.andExpect(jsonPath("$..senha").doesNotExist())
				.andExpect(jsonPath("$..senhaHash").doesNotExist());
	}

	@Test
	void salvaCpfSoComDigitosEmailEmMinusculasESenhaComoHashBcrypt() throws Exception {
		String cpf = CpfsDeTeste.gerar(2);
		cadastrar("Maria", CpfsDeTeste.formatar(cpf), "Maria@Exemplo.com", SENHA).andExpect(status().isCreated());

		Map<String, Object> usuario = jdbc.queryForMap("SELECT cpf, email, senha_hash FROM usuario WHERE cpf = ?", cpf);
		assertThat(usuario.get("cpf")).isEqualTo(cpf);
		assertThat(usuario.get("email")).isEqualTo("maria@exemplo.com");
		assertThat((String) usuario.get("senha_hash")).startsWith("$2").doesNotContain(SENHA);
	}

	@Test
	void numeroDaContaTemDigitoVerificadorValido() throws Exception {
		String resposta = cadastrar("Maria", CpfsDeTeste.gerar(3), "maria@exemplo.com", SENHA)
				.andReturn().getResponse().getContentAsString();

		String numero = JsonPath.read(resposta, "$.conta.numero");
		assertThat(GeradorNumeroConta.ehValido(numero)).isTrue();
	}

	@Test
	void naoAceitaCpfRepetidoMesmoComOutraFormatacao() throws Exception {
		String cpf = CpfsDeTeste.gerar(4);
		cadastrar("Maria", cpf, "maria@exemplo.com", SENHA).andExpect(status().isCreated());

		cadastrar("Outra Pessoa", CpfsDeTeste.formatar(cpf), "outra@exemplo.com", SENHA)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Conflito"))
				.andExpect(jsonPath("$.detail").value("Já existe uma conta com este CPF."));
	}

	@Test
	void naoAceitaEmailRepetidoMesmoComMaiusculas() throws Exception {
		cadastrar("Maria", CpfsDeTeste.gerar(5), "maria@exemplo.com", SENHA).andExpect(status().isCreated());

		cadastrar("Outra Pessoa", CpfsDeTeste.gerar(6), "MARIA@exemplo.com", SENHA)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Já existe uma conta com este e-mail."));
	}

	@Test
	void dadosInvalidosDevolvem400ComAListaDeCampos() throws Exception {
		cadastrar("", "123.456.789-00", "isto-nao-e-email", "curta")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Dados inválidos"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.campos[*].campo").value(hasItems("nome", "cpf", "email", "senha")))
				.andExpect(jsonPath("$.campos[?(@.campo == 'cpf')].mensagem").value(hasItems("CPF inválido.")));
	}

	@Test
	void jsonMalformadoDevolve400() throws Exception {
		mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("{ isto não é json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Corpo da requisição inválido"));
	}

	// ---------- login ----------

	@Test
	void loginComEmailIgnorandoMaiusculas() throws Exception {
		String numeroDaConta = numeroDaConta(cadastrar("Maria", CpfsDeTeste.gerar(7), "maria@exemplo.com", SENHA));

		login("MARIA@exemplo.com", SENHA)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.usuario.nome").value("Maria"))
				.andExpect(jsonPath("$.conta.numero").value(numeroDaConta));
	}

	@Test
	void loginComCpfComESemPontuacao() throws Exception {
		String cpf = CpfsDeTeste.gerar(8);
		cadastrar("Maria", cpf, "maria@exemplo.com", SENHA).andExpect(status().isCreated());

		login(cpf, SENHA).andExpect(status().isOk());
		login(CpfsDeTeste.formatar(cpf), SENHA).andExpect(status().isOk());
	}

	/** 60 "ç" e um número são 61 caracteres, mas 121 bytes: o BCrypt recusa acima de 72. */
	@Test
	void senhaComMuitosAcentosDa400ENaoErroInterno() throws Exception {
		cadastrar("Maria", CpfsDeTeste.gerar(1399), "maria@exemplo.com", "ç".repeat(60) + "1")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("senha"));
	}

	@Test
	void senhaErradaEUsuarioInexistenteDaoAMesmaResposta() throws Exception {
		cadastrar("Maria", CpfsDeTeste.gerar(9), "maria@exemplo.com", SENHA).andExpect(status().isCreated());

		login("maria@exemplo.com", "senhaErrada999")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("E-mail/CPF ou senha incorretos."));
		login("ninguem@exemplo.com", SENHA)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("E-mail/CPF ou senha incorretos."));
	}

	@Test
	void loginSemCamposDevolve400() throws Exception {
		login("", "")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[*].campo").value(hasItems("identificador", "senha")));
	}

	// ---------- token ----------

	@Test
	void tokenLevaSoOIdDoUsuarioEValeDezMinutos() throws Exception {
		String resposta = cadastrar("Maria", CpfsDeTeste.gerar(10), "maria@exemplo.com", SENHA)
				.andReturn().getResponse().getContentAsString();
		String token = JsonPath.read(resposta, "$.token");
		Number usuarioId = JsonPath.read(resposta, "$.usuario.id");

		Jwt jwt = jwtDecoder.decode(token);

		assertThat(jwt.getSubject()).isEqualTo(usuarioId.toString());
		assertThat(jwt.getClaims()).containsOnlyKeys("iss", "sub", "iat", "exp");
		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(10));
	}

	// ---------- rotas protegidas (usando GET /conta) ----------

	@Test
	void rotaProtegidaSemTokenDevolve401() throws Exception {
		mvc.perform(get("/conta"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
				.andExpect(jsonPath("$.detail").value("É preciso fazer login para acessar este recurso."));
	}

	@Test
	void rotaProtegidaComTokenMalformadoDevolve401() throws Exception {
		mvc.perform(get("/conta").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("O token é inválido ou expirou. Faça login novamente."));
	}

	@Test
	void rotaProtegidaComTokenExpiradoDevolve401() throws Exception {
		Instant ha1Hora = Instant.now().minus(Duration.ofHours(1));
		String expirado = gerarToken(jwtEncoder, ha1Hora, ha1Hora.plus(Duration.ofMinutes(30)));

		mvc.perform(get("/conta").header(HttpHeaders.AUTHORIZATION, "Bearer " + expirado))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("O token é inválido ou expirou. Faça login novamente."));
	}

	@Test
	void rotaProtegidaComTokenAssinadoPorOutraChaveDevolve401() throws Exception {
		byte[] outraChave = "uma-chave-diferente-que-um-atacante-teria-0123456789".getBytes(StandardCharsets.UTF_8);
		JwtEncoder encoderFalso = NimbusJwtEncoder
				.withSecretKey(new SecretKeySpec(outraChave, "HmacSHA256"))
				.algorithm(MacAlgorithm.HS256)
				.build();
		String falsificado = gerarToken(encoderFalso, Instant.now(), Instant.now().plus(Duration.ofMinutes(30)));

		mvc.perform(get("/conta").header(HttpHeaders.AUTHORIZATION, "Bearer " + falsificado))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rotaProtegidaComTokenValidoPassaPelaSeguranca() throws Exception {
		String token = JsonPath.read(cadastrar("Maria", CpfsDeTeste.gerar(11), "maria@exemplo.com", SENHA)
				.andReturn().getResponse().getContentAsString(), "$.token");

		mvc.perform(get("/conta").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.saldo").value(0.0));
	}

	// ---------- status da conta no login ----------

	@Test
	void contaBloqueadaFazLoginParaConsultar() throws Exception {
		String cpf = CpfsDeTeste.gerar(12);
		cadastrar("Maria", cpf, "maria@exemplo.com", SENHA).andExpect(status().isCreated());
		mudarStatusDaConta(cpf, "BLOQUEADA");

		login("maria@exemplo.com", SENHA)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.conta.status").value("BLOQUEADA"));
	}

	@Test
	void contaEncerradaNaoFazLoginMasSoDescobreQuemSabeASenha() throws Exception {
		String cpf = CpfsDeTeste.gerar(13);
		cadastrar("Maria", cpf, "maria@exemplo.com", SENHA).andExpect(status().isCreated());
		mudarStatusDaConta(cpf, "ENCERRADA");

		login("maria@exemplo.com", SENHA)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Conta encerrada"));
		// Com a senha errada, a resposta é a de sempre: não revela que a conta foi encerrada.
		login("maria@exemplo.com", "senhaErrada999")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("E-mail/CPF ou senha incorretos."));
	}

	@Test
	void swaggerEhPublico() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Vintém Bank API"));
	}

	// ---------- auxiliares ----------

	private void mudarStatusDaConta(String cpf, String status) {
		entityManager.flush();
		entityManager.clear();
		jdbc.update("UPDATE conta c JOIN usuario u ON u.id = c.usuario_id SET c.status = ? WHERE u.cpf = ?",
				status, cpf);
	}

	private ResultActions cadastrar(String nome, String cpf, String email, String senha) throws Exception {
		String corpo = """
				{ "nome": "%s", "cpf": "%s", "email": "%s", "senha": "%s" }
				""".formatted(nome, cpf, email, senha);
		return mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(corpo));
	}

	private ResultActions login(String identificador, String senha) throws Exception {
		String corpo = """
				{ "identificador": "%s", "senha": "%s" }
				""".formatted(identificador, senha);
		return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo));
	}

	private static String numeroDaConta(ResultActions cadastro) throws Exception {
		return JsonPath.read(cadastro.andReturn().getResponse().getContentAsString(), "$.conta.numero");
	}

	private static String gerarToken(JwtEncoder encoder, Instant emitidoEm, Instant expiraEm) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("vintem-bank")
				.subject("1")
				.issuedAt(emitidoEm)
				.expiresAt(expiraEm)
				.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}

}

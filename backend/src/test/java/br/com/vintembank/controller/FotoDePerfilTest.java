package br.com.vintembank.controller;

import static br.com.vintembank.ImagensDeTeste.abrir;
import static br.com.vintembank.ImagensDeTeste.lisa;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.chamar;
import static br.com.vintembank.RequisicoesDeTeste.encerrarConta;
import static br.com.vintembank.RequisicoesDeTeste.login;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import jakarta.persistence.EntityManager;

/** Enviar, ver, trocar e excluir a foto de perfil. O tratamento da imagem está em ProcessadorDeFotoTest. */
@TesteDeIntegracao
@Transactional
class FotoDePerfilTest {

	private static final String EMAIL = "maria@exemplo.com";
	private static final String SENHA = "senhaForte123";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	private Sessao maria;
	private Sessao joao;

	@BeforeEach
	void prepararContas() throws Exception {
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(1330), EMAIL);
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(1331), "joao@exemplo.com");
	}

	@Test
	void quemNaoTemFotoRecebe404EOLoginAvisaQueNaoHa() throws Exception {
		verFoto(maria)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Você ainda não tem foto de perfil."));
		login(mvc, EMAIL, SENHA).andExpect(jsonPath("$.usuario.fotoAtualizadaEm").isEmpty());
	}

	@Test
	void enviarTrocarEExcluir() throws Exception {
		enviar(maria, lisa("png", 300, 300, Color.BLUE))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fotoAtualizadaEm").isNotEmpty());
		login(mvc, EMAIL, SENHA).andExpect(jsonPath("$.usuario.fotoAtualizadaEm").isNotEmpty());

		enviar(maria, lisa("jpg", 300, 300, Color.RED)).andExpect(status().isOk());
		byte[] foto = verFoto(maria)
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG))
				// Sem isto, o navegador poderia tentar adivinhar o tipo do arquivo e executá-lo como página.
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andReturn().getResponse().getContentAsByteArray();
		assertThat(new Color(abrir(foto).getRGB(128, 128)).getRed()).isGreaterThan(200);

		chamar(mvc, DELETE, "/perfil/foto", maria, null, null).andExpect(status().isNoContent());
		verFoto(maria).andExpect(status().isNotFound());
		login(mvc, EMAIL, SENHA).andExpect(jsonPath("$.usuario.fotoAtualizadaEm").isEmpty());
		chamar(mvc, DELETE, "/perfil/foto", maria, null, null).andExpect(status().isNoContent());
	}

	@Test
	void aFotoDeUmaPessoaNaoApareceParaOutraNemSemLogin() throws Exception {
		enviar(maria, lisa("png", 300, 300, Color.BLUE)).andExpect(status().isOk());

		verFoto(joao).andExpect(status().isNotFound());
		verFoto(null).andExpect(status().isUnauthorized());
		enviar(null, lisa("png", 300, 300, Color.BLUE)).andExpect(status().isUnauthorized());
	}

	@Test
	void arquivoDisfarcadoDeFotoDa400EAFotoAtualContinua() throws Exception {
		enviar(maria, lisa("png", 300, 300, Color.BLUE)).andExpect(status().isOk());

		// O nome e o Content-Type dizem JPEG, mas o conteúdo é HTML.
		enviar(maria, "<script>alert(1)</script>".getBytes())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("O arquivo não é uma imagem JPEG ou PNG válida."));

		verFoto(maria).andExpect(status().isOk());
	}

	@Test
	void semArquivoDa400() throws Exception {
		enviar(maria, new byte[0])
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Envie a imagem no campo \"foto\"."));
	}

	@Test
	void meusDadosIncluiAFoto() throws Exception {
		enviar(maria, lisa("png", 300, 300, Color.BLUE)).andExpect(status().isOk());

		// "/9j/" é como começa todo JPEG em Base64.
		String corpo = chamar(mvc, GET, "/perfil/meus-dados", maria, null, null)
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		assertThat(corpo).contains("\"foto\":\"/9j/");
	}

	@Test
	void encerrarAContaApagaAFoto() throws Exception {
		enviar(maria, lisa("png", 300, 300, Color.BLUE)).andExpect(status().isOk());

		encerrarConta(mvc, maria, SENHA).andExpect(status().isNoContent());

		entityManager.flush();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM foto_perfil WHERE usuario_id = ?", Integer.class,
				maria.usuarioId())).isZero();
	}

	private ResultActions enviar(Sessao sessao, byte[] arquivo) throws Exception {
		MockMultipartFile foto = new MockMultipartFile("foto", "foto.jpg", "image/jpeg", arquivo);
		var requisicao = multipart(HttpMethod.PUT, "/perfil/foto").file(foto);
		if (sessao != null) {
			requisicao.header(HttpHeaders.AUTHORIZATION, sessao.bearer());
		}
		return mvc.perform(requisicao);
	}

	private ResultActions verFoto(Sessao sessao) throws Exception {
		return chamar(mvc, GET, "/perfil/foto", sessao, null, null);
	}

}

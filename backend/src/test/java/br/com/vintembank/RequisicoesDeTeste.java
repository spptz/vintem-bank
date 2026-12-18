package br.com.vintembank;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Atalhos para montar as requisições de cadastro e login nos testes. */
public final class RequisicoesDeTeste {

	private RequisicoesDeTeste() {
	}

	public static ResultActions cadastrar(MockMvc mvc, String nome, String cpf, String email, String senha)
			throws Exception {
		String corpo = """
				{ "nome": "%s", "cpf": "%s", "email": "%s", "senha": "%s" }
				""".formatted(nome, cpf, email, senha);
		return mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(corpo));
	}

	public static ResultActions login(MockMvc mvc, String identificador, String senha) throws Exception {
		String corpo = """
				{ "identificador": "%s", "senha": "%s" }
				""".formatted(identificador, senha);
		return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo));
	}

}

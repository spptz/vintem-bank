package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.buscarDestinatario;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.ContasDeTeste;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.util.Normalizacao;
import jakarta.persistence.EntityManager;

/** GET /contas/{numero}: a tela "para quem você está enviando", antes de confirmar a transferência. */
@TesteDeIntegracao
@Transactional
class DestinatarioTest {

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
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(600), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(601), "joao@exemplo.com");
	}

	@Test
	void mostraNomeCpfMascaradoInstituicaoAgenciaEConta() throws Exception {
		buscarDestinatario(mvc, maria, joao.numeroConta())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("João Souza"))
				.andExpect(jsonPath("$.cpfMascarado").value(Normalizacao.mascararCpf(CpfsDeTeste.gerar(601))))
				.andExpect(jsonPath("$.instituicao").value("Vintém Bank"))
				.andExpect(jsonPath("$.agencia").value("0001"))
				.andExpect(jsonPath("$.conta").value(joao.numeroConta()))
				// Nada além do necessário: nem e-mail, nem saldo, nem CPF completo.
				.andExpect(jsonPath("$.email").doesNotExist())
				.andExpect(jsonPath("$.saldo").doesNotExist())
				.andExpect(jsonPath("$.cpf").doesNotExist());
	}

	@Test
	void contaInexistenteDa404() throws Exception {
		buscarDestinatario(mvc, maria, ContasDeTeste.numeroQueNaoExiste(jdbc))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Conta não encontrada."));
	}

	@Test
	void numeroComDigitoErradoDa400() throws Exception {
		buscarDestinatario(mvc, maria, ContasDeTeste.comDigitoErrado(joao.numeroConta()))
				.andExpect(status().isBadRequest());
	}

	@Test
	void aPropriaContaDa422() throws Exception {
		buscarDestinatario(mvc, maria, maria.numeroConta())
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Esta é a sua própria conta. Informe a conta de quem vai receber."));
	}

	@Test
	void contaQueNaoPodeReceberNaoMostraOsDados() throws Exception {
		entityManager.flush();
		entityManager.clear();
		jdbc.update("UPDATE conta SET status = 'ENCERRADA' WHERE usuario_id = ?", joao.usuarioId());

		buscarDestinatario(mvc, maria, joao.numeroConta())
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.nome").doesNotExist());
	}

	@Test
	void semTokenDa401() throws Exception {
		mvc.perform(get("/contas/" + joao.numeroConta())).andExpect(status().isUnauthorized());
	}

}

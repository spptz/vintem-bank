package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.comprovante;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.extrato;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/** GET /transacoes/{id}: reabrir o comprovante a partir do extrato. */
@TesteDeIntegracao
@Transactional
class ComprovanteTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao maria;
	private Sessao joao;
	private String comprovanteDaTransferencia;
	private Number idDaTransferencia;

	@BeforeEach
	void preparar() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(950), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(951), "joao@exemplo.com");
		depositar(mvc, maria, "comprovante-dep-1", "500.00").andExpect(status().isCreated());

		comprovanteDaTransferencia = transferir(mvc, maria, "comprovante-tr-1", joao.numeroConta(), "200.00")
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		idDaTransferencia = JsonPath.read(comprovanteDaTransferencia, "$.transacaoId");
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@Test
	void quemEnviouReabreOMesmoComprovanteDeQuandoTransferiu() throws Exception {
		String reaberto = comprovante(mvc, maria, idDaTransferencia)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tipo").value("TRANSFERENCIA"))
				.andReturn().getResponse().getContentAsString();

		assertThat(reaberto).isEqualTo(comprovanteDaTransferencia);
	}

	@Test
	void quemRecebeuTambemReabre() throws Exception {
		comprovante(mvc, joao, idDaTransferencia)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.origem.nome").value("Maria da Silva"))
				.andExpect(jsonPath("$.destino.nome").value("João Souza"));
	}

	@Test
	void comprovanteDeDepositoVemNoFormatoDeDeposito() throws Exception {
		String extratoDaMaria = extrato(mvc, maria, "").andReturn().getResponse().getContentAsString();
		// Um filtro [?(...)] sempre devolve uma lista, mesmo quando só um item combina.
		java.util.List<Number> idsDeDeposito =
				JsonPath.read(extratoDaMaria, "$.itens[?(@.descricao == 'Depósito')].transacaoId");
		Number idDoDeposito = idsDeDeposito.getFirst();

		comprovante(mvc, maria, idDoDeposito)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tipo").value("DEPOSITO"))
				.andExpect(jsonPath("$.valor").value(500.0))
				.andExpect(jsonPath("$.conta").value(maria.numeroConta()))
				.andExpect(jsonPath("$.saldoApos").value(500.0))
				.andExpect(jsonPath("$.origem").doesNotExist());
	}

	@Test
	void transacaoDeOutrasPessoasDa404IgualAUmaInexistente() throws Exception {
		Sessao ana = cadastrarELogar(mvc, "Ana", CpfsDeTeste.gerar(952), "ana@exemplo.com");

		comprovante(mvc, ana, idDaTransferencia)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Transação não encontrada."));
		comprovante(mvc, ana, 999_999_999)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Transação não encontrada."));
	}

	@Test
	void idQueNaoEhNumeroDa400() throws Exception {
		comprovante(mvc, maria, "abc")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Valor inválido em 'id'."));
	}

	@Test
	void semTokenDa401() throws Exception {
		mvc.perform(get("/transacoes/" + idDaTransferencia)).andExpect(status().isUnauthorized());
	}

}

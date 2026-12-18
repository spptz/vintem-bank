package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.extrato;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

@TesteDeIntegracao
@Transactional
class ExtratoTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RelogioDeTeste relogio;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	private Sessao maria;
	private Sessao joao;
	private int chaves;

	@BeforeEach
	void preparar() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria da Silva", CpfsDeTeste.gerar(900), "maria@exemplo.com");
		joao = cadastrarELogar(mvc, "João Souza", CpfsDeTeste.gerar(901), "joao@exemplo.com");
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	// ---------- conteúdo e ordem ----------

	@Test
	void mostraDescricoesContraparteESaldoAposDoMaisRecenteParaOMaisAntigo() throws Exception {
		em("2026-12-18T10:00", () -> depositar(maria, "1000.00"));
		em("2026-12-18T11:00", () -> transferir(maria, joao, "250.00"));
		em("2026-12-18T12:00", () -> transferir(joao, maria, "50.00"));

		extrato(mvc, maria, "")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itens", hasSize(3)))
				.andExpect(jsonPath("$.itens[*].descricao").value(contains(
						"Transferência recebida de João Souza",
						"Transferência enviada para João Souza",
						"Depósito")))
				.andExpect(jsonPath("$.itens[*].tipo").value(contains("CREDITO", "DEBITO", "CREDITO")))
				.andExpect(jsonPath("$.itens[*].valor").value(contains(50.0, 250.0, 1000.0)))
				.andExpect(jsonPath("$.itens[*].saldoApos").value(contains(800.0, 750.0, 1000.0)))
				.andExpect(jsonPath("$.itens[0].contraparte.nome").value("João Souza"))
				.andExpect(jsonPath("$.itens[0].contraparte.conta").value(joao.numeroConta()))
				.andExpect(jsonPath("$.itens[2].contraparte").isEmpty())
				.andExpect(jsonPath("$.itens[0].transacaoId").isNumber())
				// A contraparte não leva CPF, nem mascarado.
				.andExpect(jsonPath("$..cpfMascarado").isEmpty());

		// O mesmo dinheiro, visto do outro lado.
		extrato(mvc, joao, "")
				.andExpect(jsonPath("$.itens[*].descricao").value(contains(
						"Transferência enviada para Maria da Silva",
						"Transferência recebida de Maria da Silva")));
	}

	@Test
	void lancamentosDeOutroUsuarioNuncaAparecem() throws Exception {
		depositar(joao, "500.00");
		depositar(maria, "100.00");

		extrato(mvc, maria, "")
				.andExpect(jsonPath("$.totalItens").value(1))
				.andExpect(jsonPath("$.itens[0].valor").value(100.0));
	}

	@Test
	void periodoSemMovimentacaoDevolveListaVazia() throws Exception {
		extrato(mvc, maria, "")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itens", hasSize(0)))
				.andExpect(jsonPath("$.totalItens").value(0))
				.andExpect(jsonPath("$.totalPaginas").value(0));
	}

	// ---------- período ----------

	@Test
	void semDatasMostraOsUltimos30Dias() throws Exception {
		em("2026-11-18T12:00", () -> depositar(maria, "1.00")); // 31 dias atrás: fora
		em("2026-11-19T00:00", () -> depositar(maria, "2.00")); // 30º dia: dentro
		em("2026-12-18T09:00", () -> depositar(maria, "3.00")); // hoje: dentro

		extrato(mvc, maria, "")
				.andExpect(jsonPath("$.periodo.inicio").value("2026-11-19"))
				.andExpect(jsonPath("$.periodo.fim").value("2026-12-18"))
				.andExpect(jsonPath("$.itens[*].valor").value(contains(3.0, 2.0)));
	}

	@Test
	void osDiasSaoContadosNoHorarioDeBrasilia() throws Exception {
		em("2026-12-17T23:59:59", () -> depositar(maria, "1.00"));
		em("2026-12-18T00:00", () -> depositar(maria, "2.00"));
		em("2026-12-18T23:59:59", () -> depositar(maria, "3.00"));

		// 23:59:59 do dia 17 em Brasília já é dia 18 em UTC, mas pertence ao extrato do dia 17.
		extrato(mvc, maria, "inicio=2026-12-18&fim=2026-12-18")
				.andExpect(jsonPath("$.itens[*].valor").value(contains(3.0, 2.0)));
		extrato(mvc, maria, "inicio=2026-12-17&fim=2026-12-17")
				.andExpect(jsonPath("$.itens[*].valor").value(contains(1.0)));
	}

	@Test
	void exatamenteUmAnoPassa() throws Exception {
		extrato(mvc, maria, "inicio=2025-12-18&fim=2026-12-18").andExpect(status().isOk());
	}

	// ---------- paginação ----------

	@Test
	void paginasNaoRepetemNemPerdemLancamentos() throws Exception {
		for (int minuto = 0; minuto < 25; minuto++) {
			em("2026-12-18T10:%02d".formatted(minuto), () -> depositar(maria, "1.00"));
		}

		List<Object> ids = new ArrayList<>();
		for (int pagina = 1; pagina <= 3; pagina++) {
			String json = extrato(mvc, maria, "tamanho=10&pagina=" + pagina)
					.andExpect(jsonPath("$.totalItens").value(25))
					.andExpect(jsonPath("$.totalPaginas").value(3))
					.andExpect(jsonPath("$.pagina").value(pagina))
					.andReturn().getResponse().getContentAsString();
			ids.addAll(JsonPath.read(json, "$.itens[*].lancamentoId"));
		}

		assertThat(ids).hasSize(25).doesNotHaveDuplicates();
	}

	@Test
	void lancamentosNoMesmoInstanteMantemAOrdemEntrePaginas() throws Exception {
		// Relógio parado: os 5 depósitos têm exatamente a mesma data e hora. Só o id desempata.
		for (int i = 0; i < 5; i++) {
			depositar(maria, "1.00");
		}

		List<Object> ids = new ArrayList<>();
		for (int pagina = 1; pagina <= 3; pagina++) {
			ids.addAll(JsonPath.read(extrato(mvc, maria, "tamanho=2&pagina=" + pagina)
					.andReturn().getResponse().getContentAsString(), "$.itens[*].lancamentoId"));
		}

		assertThat(ids).hasSize(5).doesNotHaveDuplicates();
		assertThat(ids.stream().map(id -> ((Number) id).longValue()).toList())
				.isSortedAccordingTo((a, b) -> Long.compare(b, a)); // do maior id para o menor
	}

	@Test
	void paginaAlemDoFimVemVaziaComOsTotaisCertos() throws Exception {
		depositar(maria, "1.00");
		depositar(maria, "2.00");

		extrato(mvc, maria, "tamanho=1&pagina=9")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itens", hasSize(0)))
				.andExpect(jsonPath("$.totalItens").value(2))
				.andExpect(jsonPath("$.totalPaginas").value(2));
	}

	// ---------- erros ----------

	@Test
	void parametrosInvalidosDao400ComMensagemClara() throws Exception {
		esperarErro("inicio=2026-13-40", "Data inválida em 'inicio'. Use o formato AAAA-MM-DD.");
		esperarErro("fim=ontem", "Data inválida em 'fim'. Use o formato AAAA-MM-DD.");
		esperarErro("inicio=2026-12-18&fim=2026-12-01", "A data inicial não pode ser depois da final.");
		esperarErro("inicio=2025-12-17&fim=2026-12-18", "O período máximo é de 1 ano por consulta.");
		esperarErro("pagina=0", "A página começa em 1.");
		esperarErro("pagina=abc", "Valor inválido em 'pagina'.");
		esperarErro("tamanho=0", "O tamanho da página deve ser de 1 a 100.");
		esperarErro("tamanho=101", "O tamanho da página deve ser de 1 a 100.");
	}

	// ---------- desempenho: sem N+1 ----------

	/**
	 * O problema N+1: buscar 1 lista e depois fazer 1 consulta extra POR ITEM (para a transação,
	 * a outra conta, o nome do titular...). Com 50 lançamentos, seriam dezenas de consultas.
	 *
	 * Este teste conta as consultas com as estatísticas do Hibernate: o extrato com 5 itens e o
	 * extrato com 50 itens precisam fazer exatamente o mesmo número de consultas.
	 */
	@Test
	void oNumeroDeConsultasNaoCresceComONumeroDeLancamentos() throws Exception {
		Sessao ana = cadastrarELogar(mvc, "Ana", CpfsDeTeste.gerar(902), "ana@exemplo.com");
		depositar(ana, "1000.00");
		for (int i = 0; i < 4; i++) {
			transferir(ana, maria, "1.00"); // transferências: o pior caso, com origem e destino
		}
		long comCincoItens = consultasDoExtrato(maria, "tamanho=3");

		for (int i = 0; i < 45; i++) {
			transferir(ana, maria, "1.00");
		}
		long comCinquentaItens = consultasDoExtrato(maria, "tamanho=30");

		assertThat(comCinquentaItens).isEqualTo(comCincoItens);
		// Uma para achar a conta, uma para a página e uma para contar o total.
		assertThat(comCincoItens).isEqualTo(3);
	}

	// ---------- auxiliares ----------

	private long consultasDoExtrato(Sessao sessao, String parametros) throws Exception {
		// Grava o que estiver pendente antes de começar a contar, para não somar o que não é do extrato.
		entityManager.flush();
		entityManager.clear();
		Statistics estatisticas = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		estatisticas.clear();

		extrato(mvc, sessao, parametros).andExpect(status().isOk());

		return estatisticas.getPrepareStatementCount();
	}

	private void esperarErro(String parametros, String mensagem) throws Exception {
		extrato(mvc, maria, parametros)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(mensagem));
	}

	/** Deposita com uma chave de idempotência nova a cada chamada. */
	private void depositar(Sessao sessao, String valor) throws Exception {
		RequisicoesDeTeste.depositar(mvc, sessao, "extrato-" + (++chaves), valor)
				.andExpect(status().isCreated());
	}

	private void transferir(Sessao origem, Sessao destino, String valor) throws Exception {
		RequisicoesDeTeste.transferir(mvc, origem, "extrato-" + (++chaves), destino.numeroConta(), valor)
				.andExpect(status().isCreated());
	}

	/** Executa uma ação com o relógio parado num horário de Brasília. */
	private void em(String dataHora, Acao acao) throws Exception {
		relogio.fixarEm(LocalDateTime.parse(dataHora).atZone(RelogioDeTeste.BRASILIA).toInstant());
		acao.executar();
		relogio.fixarEmBrasilia("2026-12-18T14:00");
	}

	@FunctionalInterface
	private interface Acao {
		void executar() throws Exception;
	}

}

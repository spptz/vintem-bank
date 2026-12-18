package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.Concorrencia;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Obrigatório: "várias transferências simultâneas na mesma conta: o saldo não fica negativo
 * e a soma total das contas não muda". Mais o teste de deadlock e o de idempotência simultânea.
 *
 * Não é @Transactional: cada requisição roda na sua própria transação, como em produção.
 */
@TesteDeIntegracao
class TransferenciaConcorrenciaTest {

	private static final String[] EMAILS = { "conc-a@exemplo.com", "conc-b@exemplo.com", "conc-c@exemplo.com",
			"conc-d@exemplo.com" };

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	private Sessao ana;
	private Sessao bia;
	private Sessao caio;
	private Sessao davi;

	@BeforeEach
	void preparar() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		ana = cadastrarELogar(mvc, "Ana", CpfsDeTeste.gerar(800), EMAILS[0]);
		bia = cadastrarELogar(mvc, "Bia", CpfsDeTeste.gerar(801), EMAILS[1]);
		caio = cadastrarELogar(mvc, "Caio", CpfsDeTeste.gerar(802), EMAILS[2]);
		davi = cadastrarELogar(mvc, "Davi", CpfsDeTeste.gerar(803), EMAILS[3]);
	}

	@AfterEach
	void limpar() {
		relogio.voltarAoNormal();
		LimpezaDeTeste.apagarUsuarios(jdbc, EMAILS);
	}

	@Test
	void trintaTransferenciasSimultaneasComSaldoParaDezNaoDeixamOSaldoNegativo() throws Exception {
		depositar(mvc, ana, "conc-deposito-ana", "100.00").andExpect(status().isCreated());
		Sessao[] destinos = { bia, caio, davi };

		// 30 transferências de R$ 10,00 ao mesmo tempo, mas a Ana só tem R$ 100,00.
		List<Integer> respostas = Concorrencia.dispararAoMesmoTempo(30,
				i -> transferir(mvc, ana, "conc-transf-" + i, destinos[i % 3].numeroConta(), "10.00")
						.andReturn().getResponse().getStatus());

		// Exatamente 10 passam; as outras 20 encontram o saldo já zerado.
		assertThat(respostas).filteredOn(s -> s == 201).hasSize(10);
		assertThat(respostas).filteredOn(s -> s == 422).hasSize(20);

		assertThat(saldo(ana)).isEqualByComparingTo("0.00");
		assertThat(jdbc.queryForObject("SELECT MIN(saldo) FROM conta WHERE id IN (%s)".formatted(idsDasContas()),
				BigDecimal.class)).isGreaterThanOrEqualTo(BigDecimal.ZERO);
		// O dinheiro só trocou de lugar: a soma das quatro contas continua R$ 100,00.
		assertThat(somaDasContas()).isEqualByComparingTo("100.00");
	}

	@Test
	void idaEVoltaAoMesmoTempoNaoCausaDeadlock() throws Exception {
		depositar(mvc, ana, "conc-deposito-ana", "1000.00").andExpect(status().isCreated());
		depositar(mvc, bia, "conc-deposito-bia", "1000.00").andExpect(status().isCreated());

		// Metade Ana → Bia, metade Bia → Ana, todas juntas. Sem travar em ordem de id, uma requisição
		// travaria a conta da Ana e esperaria a da Bia enquanto outra faz o contrário: deadlock.
		List<Integer> respostas = Concorrencia.dispararAoMesmoTempo(40, i -> {
			boolean daAnaParaBia = i % 2 == 0;
			Sessao origem = daAnaParaBia ? ana : bia;
			Sessao destino = daAnaParaBia ? bia : ana;
			return transferir(mvc, origem, "conc-ida-volta-" + i, destino.numeroConta(), "10.00")
					.andReturn().getResponse().getStatus();
		});

		assertThat(respostas).containsOnly(201);
		assertThat(saldo(ana)).isEqualByComparingTo("1000.00");
		assertThat(saldo(bia)).isEqualByComparingTo("1000.00");
		assertThat(somaDasContas()).isEqualByComparingTo("2000.00");
	}

	@Test
	void dezRepeticoesSimultaneasDaMesmaChaveTransferemUmaVezSo() throws Exception {
		depositar(mvc, ana, "conc-deposito-ana", "100.00").andExpect(status().isCreated());

		List<MockHttpServletResponse> respostas = Concorrencia.dispararAoMesmoTempo(10,
				i -> transferir(mvc, ana, "conc-mesma-chave", bia.numeroConta(), "10.00").andReturn().getResponse());

		assertThat(respostas).extracting(MockHttpServletResponse::getStatus).containsOnly(201);
		assertThat(respostas).extracting(r -> r.getHeader("Idempotent-Replayed")).containsOnlyOnce("false");
		assertThat(respostas.stream().map(r -> transacaoId(r)).distinct()).hasSize(1);
		assertThat(saldo(ana)).isEqualByComparingTo("90.00");
		assertThat(saldo(bia)).isEqualByComparingTo("10.00");
	}

	// ---------- auxiliares ----------

	private BigDecimal saldo(Sessao sessao) {
		return jdbc.queryForObject("SELECT saldo FROM conta WHERE usuario_id = ?", BigDecimal.class, sessao.usuarioId());
	}

	private BigDecimal somaDasContas() {
		return jdbc.queryForObject("SELECT SUM(saldo) FROM conta WHERE id IN (%s)".formatted(idsDasContas()),
				BigDecimal.class);
	}

	private String idsDasContas() {
		List<Long> ids = jdbc.queryForList("""
				SELECT c.id FROM conta c JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (?, ?, ?, ?)""", Long.class, (Object[]) EMAILS);
		return String.join(",", ids.stream().map(String::valueOf).toList());
	}

	private static Object transacaoId(MockHttpServletResponse resposta) {
		try {
			return JsonPath.read(resposta.getContentAsString(), "$.transacaoId");
		} catch (java.io.UnsupportedEncodingException e) {
			throw new IllegalStateException(e);
		}
	}

}

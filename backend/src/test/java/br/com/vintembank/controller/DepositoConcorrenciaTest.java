package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import br.com.vintembank.Concorrencia;
import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;

/**
 * Depósitos chegando ao mesmo tempo na mesma conta. Não é @Transactional: cada requisição
 * roda na sua própria transação, como em produção, e o teste apaga o que criou no fim.
 */
@TesteDeIntegracao
class DepositoConcorrenciaTest {

	private static final String EMAIL = "concorrencia-deposito@exemplo.com";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void apagarUsuarioDeTeste() {
		LimpezaDeTeste.apagarUsuario(jdbc, EMAIL);
	}

	@Test
	void vinteDepositosSimultaneosNaoPerdemNenhumaSoma() throws Exception {
		Sessao sessao = cadastrarELogar(mvc, "Alvo", CpfsDeTeste.gerar(400), EMAIL);

		List<Integer> respostas = Concorrencia.dispararAoMesmoTempo(20,
				i -> depositar(mvc, sessao, "chave-simultanea-" + i, "10.00").andReturn().getResponse().getStatus());

		assertThat(respostas).containsOnly(201);
		// Sem a trava, duas requisições poderiam ler saldo 30, somar 10 e as duas gravarem 40: R$ 10 sumiriam.
		assertThat(saldo(sessao)).isEqualByComparingTo("200.00");

		// Cada depósito viu o saldo deixado pelo anterior: os "saldos após" são 10, 20, 30... 200, sem repetição.
		List<BigDecimal> saldosApos = jdbc.queryForList(
				"SELECT saldo_apos FROM lancamento WHERE conta_id = (SELECT id FROM conta WHERE usuario_id = ?) "
						+ "ORDER BY saldo_apos", BigDecimal.class, sessao.usuarioId());
		List<BigDecimal> esperados = IntStream.rangeClosed(1, 20)
				.mapToObj(n -> new BigDecimal(n * 10).setScale(2))
				.toList();
		assertThat(saldosApos).usingElementComparator(BigDecimal::compareTo).containsExactlyElementsOf(esperados);
	}

	@Test
	void dezRepeticoesSimultaneasDaMesmaChaveDepositamUmaVezSo() throws Exception {
		Sessao sessao = cadastrarELogar(mvc, "Alvo", CpfsDeTeste.gerar(401), EMAIL);

		List<MockHttpServletResponse> respostas = Concorrencia.dispararAoMesmoTempo(10,
				i -> depositar(mvc, sessao, "chave-unica-repetida", "10.00").andReturn().getResponse());

		assertThat(respostas).extracting(MockHttpServletResponse::getStatus).containsOnly(201);
		// Uma requisição depositou de fato; as outras nove receberam o comprovante dela.
		assertThat(respostas).extracting(r -> r.getHeader("Idempotent-Replayed"))
				.containsOnlyOnce("false")
				.filteredOn("true"::equals).hasSize(9);
		List<Object> ids = respostas.stream()
				.map(r -> (Object) JsonPath.read(conteudo(r), "$.transacaoId"))
				.distinct().toList();
		assertThat(ids).hasSize(1);

		assertThat(saldo(sessao)).isEqualByComparingTo("10.00");
	}

	private BigDecimal saldo(Sessao sessao) {
		return jdbc.queryForObject("SELECT saldo FROM conta WHERE usuario_id = ?", BigDecimal.class,
				sessao.usuarioId());
	}

	private static String conteudo(MockHttpServletResponse resposta) {
		try {
			return resposta.getContentAsString();
		} catch (java.io.UnsupportedEncodingException e) {
			throw new IllegalStateException(e);
		}
	}

}

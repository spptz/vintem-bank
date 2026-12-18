package br.com.vintembank.controller;

import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockingDetails;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.LimpezaDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.TipoLancamento;
import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.repository.LancamentoRepository;

/**
 * Obrigatório: "erro no meio da operação desfaz tudo".
 *
 * O @MockitoSpyBean troca o repositório de lançamentos por um "espião": ele funciona normalmente,
 * mas o teste pode mudar o comportamento de um método. Aqui, ele falha de propósito ao gravar o
 * lançamento de CRÉDITO de uma transferência, que acontece DEPOIS de o saldo da origem já ter sido
 * debitado, da transação ter sido gravada e do lançamento de débito também.
 *
 * Se a transferência é mesmo atômica, nada disso pode sobrar no banco.
 *
 * Não é @Transactional: precisamos ver o que a aplicação de fato confirmou (ou desfez) no banco.
 */
@TesteDeIntegracao
class TransferenciaFalhaNoMeioTest {

	private static final String EMAIL_MARIA = "falha-maria@exemplo.com";
	private static final String EMAIL_JOAO = "falha-joao@exemplo.com";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private RelogioDeTeste relogio;

	@MockitoSpyBean
	private LancamentoRepository lancamentos;

	private Sessao maria;
	private Sessao joao;

	/**
	 * O comportamento normal do espião. Um repositório Spring Data é só uma interface: não há "método
	 * real" para chamar (callRealMethod falha). O espião que o Spring cria repassa cada chamada ao
	 * repositório de verdade, e é esse repasse que guardamos aqui para usar quando não queremos falhar.
	 */
	private Answer<?> comportamentoNormal;

	@BeforeEach
	void preparar() throws Exception {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		maria = cadastrarELogar(mvc, "Maria", CpfsDeTeste.gerar(700), EMAIL_MARIA);
		joao = cadastrarELogar(mvc, "João", CpfsDeTeste.gerar(701), EMAIL_JOAO);
		depositar(mvc, maria, "falha-deposito-1", "500.00").andExpect(status().isCreated());

		comportamentoNormal = mockingDetails(lancamentos).getMockCreationSettings().getDefaultAnswer();
		doAnswer(chamada -> {
			Lancamento lancamento = chamada.getArgument(0);
			boolean creditoDeTransferencia = lancamento.getTipo() == TipoLancamento.CREDITO
					&& lancamento.getTransacao().getTipo() == TipoTransacao.TRANSFERENCIA;
			if (creditoDeTransferencia) {
				throw new IllegalStateException("Falha simulada no meio da transferência");
			}
			return comportamentoNormal.answer(chamada);
		}).when(lancamentos).save(any());

		// Esquece as chamadas feitas na preparação (o depósito acima), para o teste contar só as dele.
		org.mockito.Mockito.clearInvocations(lancamentos);
	}

	@AfterEach
	void limpar() {
		relogio.voltarAoNormal();
		LimpezaDeTeste.apagarUsuarios(jdbc, EMAIL_MARIA, EMAIL_JOAO);
	}

	@Test
	void erroDepoisDoDebitoDesfazTudo() throws Exception {
		transferir(mvc, maria, "falha-transf-1", joao.numeroConta(), "200.00")
				.andExpect(status().isInternalServerError());

		// Prova de que a falha foi mesmo no meio: o lançamento de débito chegou a ser gravado
		// (1ª chamada a save) antes de o de crédito falhar (2ª chamada).
		org.mockito.Mockito.verify(lancamentos, org.mockito.Mockito.times(2)).save(any());

		// Nenhum centavo saiu da Maria, nenhum chegou ao João.
		assertThat(saldo(maria)).isEqualByComparingTo("500.00");
		assertThat(saldo(joao)).isEqualByComparingTo("0.00");
		// A transação e o lançamento de débito, que chegaram a ser gravados, também foram desfeitos.
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM transacao WHERE chave_idempotencia = ?",
				Integer.class, "falha-transf-1")).isZero();
		assertThat(jdbc.queryForObject("""
				SELECT COUNT(*) FROM lancamento l JOIN conta c ON c.id = l.conta_id
				WHERE c.usuario_id = ? AND l.tipo = 'DEBITO'""", Integer.class, maria.usuarioId())).isZero();
	}

	@Test
	void depoisDaFalhaAMesmaChavePodeSerUsadaDeNovo() throws Exception {
		transferir(mvc, maria, "falha-transf-2", joao.numeroConta(), "200.00")
				.andExpect(status().isInternalServerError());

		// Como nada foi gravado, a chave continua livre: o cliente pode tentar de novo com ela.
		doAnswer(comportamentoNormal).when(lancamentos).save(any());
		transferir(mvc, maria, "falha-transf-2", joao.numeroConta(), "200.00").andExpect(status().isCreated());

		assertThat(saldo(maria)).isEqualByComparingTo("300.00");
		assertThat(saldo(joao)).isEqualByComparingTo("200.00");
	}

	private BigDecimal saldo(Sessao sessao) {
		return jdbc.queryForObject("SELECT saldo FROM conta WHERE usuario_id = ?", BigDecimal.class, sessao.usuarioId());
	}

}

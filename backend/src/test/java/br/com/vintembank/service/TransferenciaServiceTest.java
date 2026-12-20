package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.vintembank.config.TransferenciaProperties;
import br.com.vintembank.config.VintemProperties;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.TipoLancamento;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.repository.CategoriaRepository;
import br.com.vintembank.repository.ChavePixRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.TransacaoRepository;

/**
 * Teste de unidade com Mockito: o service é testado sozinho, sem Spring e sem banco.
 * Os repositórios são "mocks", objetos falsos cujo comportamento o teste define
 * (when(...).thenReturn(...)) e cujas chamadas o teste confere depois (verify(...)).
 */
@ExtendWith(MockitoExtension.class)
class TransferenciaServiceTest {

	private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
	private static final TransferenciaProperties REGRAS =
			new TransferenciaProperties(new BigDecimal("10000.00"), 20, 6);
	private static final VintemProperties GERAL = new VintemProperties(BRASILIA);

	@Mock
	private ContaRepository contas;

	@Mock
	private TransacaoRepository transacoes;

	@Mock
	private LancamentoRepository lancamentos;

	@Mock
	private ChavePixRepository chavesPix;

	@Mock
	private CategoriaRepository categorias;

	@Mock
	private NotificacaoService notificacoes;

	private Conta maria;
	private Conta joao;

	@BeforeEach
	void prepararContas() {
		maria = conta(7L, "Maria", "111111-1", "1000.00");
		joao = conta(3L, "João", "222222-2", "0.00");

		// lenient: nem todo teste usa todos estes "comportamentos", e o Mockito reclamaria dos não usados.
		lenient().when(contas.idPorUsuario(70L)).thenReturn(Optional.of(7L));
		lenient().when(contas.idPorNumero("222222-2")).thenReturn(Optional.of(3L));
		lenient().when(contas.travarPorId(7L)).thenReturn(Optional.of(maria));
		lenient().when(contas.travarPorId(3L)).thenReturn(Optional.of(joao));
		lenient().when(transacoes.findByChaveIdempotencia(anyString())).thenReturn(Optional.empty());
		lenient().when(transacoes.somarEnviadoDesde(anyLong(), any())).thenReturn(BigDecimal.ZERO);
		lenient().when(transacoes.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
		lenient().when(lancamentos.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
	}

	@Test
	void travaPrimeiroAContaDeMenorIdMesmoQuandoElaEhODestino() {
		servico(deDia()).transferir(70L, "222222-2", new BigDecimal("100.00"), null, null, "chave-1");

		// Maria (id 7) envia para João (id 3): mesmo assim, a conta 3 é travada antes da 7.
		InOrder ordem = inOrder(contas);
		ordem.verify(contas).travarPorId(3L);
		ordem.verify(contas).travarPorId(7L);
	}

	@Test
	void transferenciaDebitaCreditaEGravaUmaTransacaoEDoisLancamentos() {
		servico(deDia()).transferir(70L, "222222-2", new BigDecimal("250.00"), null, null, "chave-1");

		assertThat(maria.getSaldo()).isEqualByComparingTo("750.00");
		assertThat(joao.getSaldo()).isEqualByComparingTo("250.00");
		verify(transacoes, times(1)).save(any(Transacao.class));

		ArgumentCaptor<Lancamento> capturados = ArgumentCaptor.forClass(Lancamento.class);
		verify(lancamentos, times(2)).save(capturados.capture());
		List<Lancamento> gravados = capturados.getAllValues();
		assertThat(gravados).extracting(Lancamento::getTipo)
				.containsExactly(TipoLancamento.DEBITO, TipoLancamento.CREDITO);
		assertThat(gravados.get(0).getSaldoApos()).isEqualByComparingTo("750.00");
		assertThat(gravados.get(1).getSaldoApos()).isEqualByComparingTo("250.00");
	}

	@Test
	void saldoInsuficienteNaoMexeEmNadaNemGravaNada() {
		assertThatThrownBy(() -> servico(deDia()).transferir(70L, "222222-2", new BigDecimal("1000.01"), null, null, "chave-1"))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessage("Saldo insuficiente. Seu saldo disponível é R$ 1.000,00.");

		assertThat(maria.getSaldo()).isEqualByComparingTo("1000.00");
		assertThat(joao.getSaldo()).isEqualByComparingTo("0.00");
		verify(transacoes, never()).save(any());
		verify(lancamentos, never()).save(any());
	}

	@Test
	void repeticaoComAMesmaChaveNaoGravaNada() {
		Transacao anterior = Transacao.transferencia(maria, joao, new BigDecimal("100.00"),
				deDia().instant(), "chave-1", false, null);
		when(transacoes.findByChaveIdempotencia("chave-1")).thenReturn(Optional.of(anterior));

		ResultadoIdempotente<?> resultado =
				servico(deDia()).transferir(70L, "222222-2", new BigDecimal("100.00"), null, null, "chave-1");

		assertThat(resultado.repetido()).isTrue();
		assertThat(maria.getSaldo()).isEqualByComparingTo("1000.00");
		verify(transacoes, never()).save(any());
		verify(lancamentos, never()).save(any());
	}

	@Test
	void aNoiteSomaOQueJaSaiuDesdeAs20h() {
		Clock vinteETresHoras = emBrasilia("2026-12-18T23:00");
		when(transacoes.somarEnviadoDesde(anyLong(), any())).thenReturn(new BigDecimal("9500.00"));

		assertThatThrownBy(() -> servico(vinteETresHoras).transferir(70L, "222222-2", new BigDecimal("500.01"), null, null, "chave-1"))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Você ainda pode transferir R$ 500,00 até as 6h.");

		// Confere que a soma foi pedida a partir das 20h do mesmo dia, no horário de Brasília.
		verify(transacoes).somarEnviadoDesde(7L,
				LocalDateTime.parse("2026-12-18T20:00").atZone(BRASILIA).toInstant());
	}

	@Test
	void deDiaSomaOQueJaSaiuDesdeAs6h() {
		when(transacoes.somarEnviadoDesde(anyLong(), any())).thenReturn(new BigDecimal("19500.00"));

		assertThatThrownBy(() -> servico(deDia()).transferir(70L, "222222-2", new BigDecimal("500.01"), null, null, "chave-1"))
				.isInstanceOf(RegraDeNegocioException.class)
				.hasMessage("Seu limite é de R$ 20.000,00 por dia, das 6h às 20h. "
						+ "Você ainda pode transferir R$ 500,00 hoje.");
		verify(transacoes).somarEnviadoDesde(7L,
				LocalDateTime.parse("2026-12-18T06:00").atZone(BRASILIA).toInstant());
	}

	// ---------- auxiliares ----------

	private TransferenciaService servico(Clock relogio) {
		return new TransferenciaService(contas, transacoes, lancamentos,
				new LimiteDeTransferencia(transacoes, REGRAS, GERAL), chavesPix, categorias, notificacoes, relogio);
	}

	private static Clock deDia() {
		return emBrasilia("2026-12-18T14:00");
	}

	private static Clock emBrasilia(String dataHora) {
		return Clock.fixed(LocalDateTime.parse(dataHora).atZone(BRASILIA).toInstant(), ZoneOffset.UTC);
	}

	/** Cria uma conta de verdade (não um mock) e define o id "por fora", como o banco faria. */
	private static Conta conta(Long id, String nome, String numero, String saldo) {
		Usuario titular = new Usuario(nome, "52998224725", nome.toLowerCase() + "@exemplo.com", "hash");
		Conta conta = new Conta(titular, numero);
		ReflectionTestUtils.setField(conta, "id", id);
		BigDecimal valor = new BigDecimal(saldo);
		if (valor.signum() > 0) {
			conta.creditar(valor);
		}
		return conta;
	}

}

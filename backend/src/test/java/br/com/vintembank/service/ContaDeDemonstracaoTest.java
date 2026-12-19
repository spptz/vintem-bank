package br.com.vintembank.service;

import static br.com.vintembank.RequisicoesDeTeste.buscarDestinatario;
import static br.com.vintembank.RequisicoesDeTeste.cadastrar;
import static br.com.vintembank.RequisicoesDeTeste.cadastrarELogar;
import static br.com.vintembank.RequisicoesDeTeste.depositar;
import static br.com.vintembank.RequisicoesDeTeste.transferir;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.CpfsDeTeste;
import br.com.vintembank.RelogioDeTeste;
import br.com.vintembank.RequisicoesDeTeste.Sessao;
import br.com.vintembank.TesteDeIntegracao;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.repository.ChavePixRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.UsuarioRepository;

/** Nos testes a conta não é criada ao subir (application-test.yml), então cada teste a cria. */
@TesteDeIntegracao
@Transactional
class ContaDeDemonstracaoTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UsuarioRepository usuarios;

	@Autowired
	private ContaRepository contas;

	@Autowired
	private ChavePixRepository chaves;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private RelogioDeTeste relogio;

	private ContaDeDemonstracao demonstracao;

	@BeforeEach
	void criar() {
		relogio.fixarEmBrasilia("2026-12-18T14:00");
		demonstracao = new ContaDeDemonstracao(usuarios, contas, chaves, passwordEncoder);
		demonstracao.run(null);
	}

	@AfterEach
	void voltarRelogio() {
		relogio.voltarAoNormal();
	}

	@Test
	void umVisitanteConsegueTransferirParaEla() throws Exception {
		assertThat(GeradorNumeroConta.ehValido(ContaDeDemonstracao.NUMERO)).isTrue();
		Sessao visitante = cadastrarELogar(mvc, "Visitante", CpfsDeTeste.gerar(1460), "visitante@exemplo.com");
		depositar(mvc, visitante, "deposito-1", "50.00").andExpect(status().isCreated());

		buscarDestinatario(mvc, visitante, ContaDeDemonstracao.NUMERO)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Conta de Demonstração"));
		transferir(mvc, visitante, "transferencia-1", ContaDeDemonstracao.NUMERO, "20.00")
				.andExpect(status().isCreated());
	}

	@Test
	void reiniciarAApiNaoCriaOutra() {
		long antes = usuarios.count();
		long chavesAntes = chaves.count();

		demonstracao.run(null);

		assertThat(usuarios.count()).isEqualTo(antes);
		assertThat(chaves.count()).isEqualTo(chavesAntes);
	}

	/** A conta que já está no site foi criada antes de existir Pix. */
	@Test
	void contaAntigaSemChaveGanhaUmaNaProximaSubida() {
		Long contaId = contas.idPorNumero(ContaDeDemonstracao.NUMERO).orElseThrow();
		chaves.deleteByContaId(contaId);
		chaves.flush();

		demonstracao.run(null);

		assertThat(chaves.contaDaChave(TipoChavePix.EMAIL, ContaDeDemonstracao.CHAVE_PIX)).contains(contaId);
	}

	@Test
	void ninguemConsegueSeCadastrarComOCpfDela() throws Exception {
		cadastrar(mvc, "Visitante", "00000000000", "visitante@exemplo.com", "senhaForte123")
				.andExpect(status().isBadRequest());
	}

}

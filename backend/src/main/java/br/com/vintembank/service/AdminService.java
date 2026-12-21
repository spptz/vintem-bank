package br.com.vintembank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.AcoesAdminResponse;
import br.com.vintembank.dto.AcaoAdminResponse;
import br.com.vintembank.dto.AdminContaDetalheResponse;
import br.com.vintembank.dto.AdminContaResponse;
import br.com.vintembank.dto.AdminContasResponse;
import br.com.vintembank.dto.Comprovante;
import br.com.vintembank.dto.ComprovanteDepositoResponse;
import br.com.vintembank.dto.ExtratoResponse;
import br.com.vintembank.entity.AcaoAdmin;
import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.TipoAcaoAdmin;
import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.repository.AcaoAdminRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.TransacaoRepository;
import br.com.vintembank.repository.UsuarioRepository;
import br.com.vintembank.util.Normalizacao;

/**
 * O painel de administração: achar contas, ver o extrato delas, bloquear e desbloquear.
 * Quem chega aqui já passou pelo SomenteAdminInterceptor. Tudo o que olha ou muda o dinheiro de outra pessoa
 * fica no registro de ações (AcaoAdmin).
 */
@Service
public class AdminService {

	private static final Logger log = LoggerFactory.getLogger(AdminService.class);

	private static final int POR_PAGINA = 20;
	private static final int HISTORICO_DA_CONTA = 10;

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final TransacaoRepository transacoes;
	private final LancamentoRepository lancamentos;
	private final AcaoAdminRepository acoes;
	private final ExtratoService extrato;
	private final TransacaoService comprovantes;
	private final NotificacaoService notificacoes;
	private final Clock relogio;

	public AdminService(UsuarioRepository usuarios, ContaRepository contas, TransacaoRepository transacoes,
			LancamentoRepository lancamentos, AcaoAdminRepository acoes, ExtratoService extrato,
			TransacaoService comprovantes, NotificacaoService notificacoes, Clock relogio) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.transacoes = transacoes;
		this.lancamentos = lancamentos;
		this.acoes = acoes;
		this.extrato = extrato;
		this.comprovantes = comprovantes;
		this.notificacoes = notificacoes;
		this.relogio = relogio;
	}

	/**
	 * Um campo só, como o de Transferir: o formato diz o que é. 11 dígitos é CPF; "000000-0", conta; com @,
	 * e-mail; o resto, parte do nome. Vazio lista todas, pelo nome.
	 */
	@Transactional(readOnly = true)
	public AdminContasResponse buscar(String busca, int pagina) {
		if (pagina < 1) {
			throw new RequisicaoInvalidaException("A página começa em 1.");
		}
		String termo = busca == null ? "" : busca.strip();
		String digitos = Normalizacao.somenteDigitos(termo);
		boolean ehCpf = digitos.length() == 11 && termo.matches("[\\d.\\-\\s]+");
		boolean ehConta = termo.matches("\\d{6}-\\d");
		boolean ehEmail = termo.contains("@");
		// O "!" escapa os curingas do LIKE: quem busca "50%" procura o texto, não "50 e qualquer coisa".
		String nome = ehCpf || ehConta || ehEmail ? null
				: "%" + termo.toLowerCase().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
		Page<AdminContaResponse> encontradas = contas.buscarParaAdmin(nome, ehEmail ? Normalizacao.email(termo) : null,
				ehCpf ? digitos : null, ehConta ? termo : null, PageRequest.of(pagina - 1, POR_PAGINA));
		return new AdminContasResponse(encontradas.getContent(), pagina, encontradas.getTotalPages(),
				encontradas.getTotalElements());
	}

	@Transactional(readOnly = true)
	public AdminContaDetalheResponse conta(String numero) {
		Conta conta = buscarConta(numero);
		return new AdminContaDetalheResponse(resumo(conta),
				acoes.daConta(conta.getId(), PageRequest.of(0, HISTORICO_DA_CONTA)));
	}

	/** Ver o extrato de alguém também fica registrado. */
	@Transactional
	public ExtratoResponse extrato(Long adminId, String numero, LocalDate inicio, LocalDate fim, Categoria categoria,
			int pagina) {
		Conta conta = buscarConta(numero);
		ExtratoResponse resposta = extrato.consultarConta(conta.getId(), inicio, fim, categoria, pagina, POR_PAGINA);
		registrar(admin(adminId), TipoAcaoAdmin.VER_EXTRATO, conta, null, null);
		return resposta;
	}

	@Transactional
	public Comprovante comprovante(Long adminId, Long transacaoId) {
		Transacao transacao = transacoes.findById(transacaoId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Transação não encontrada."));
		Conta conta = transacao.getContaOrigem() != null ? transacao.getContaOrigem() : transacao.getContaDestino();
		registrar(admin(adminId), TipoAcaoAdmin.VER_COMPROVANTE, conta, transacao, null);
		if (transacao.getTipo() == TipoTransacao.DEPOSITO) {
			return ComprovanteDepositoResponse.de(transacao,
					lancamentos.findByTransacaoIdAndContaId(transacaoId, transacao.getContaDestino().getId()).orElseThrow());
		}
		return comprovantes.comprovanteDe(transacao, null);
	}

	/** Usuário antes da conta: a mesma ordem de travas do resto do sistema. */
	@Transactional
	public AdminContaResponse bloquear(Long adminId, String numero, String motivo) {
		Usuario admin = travarAdmin(adminId);
		Conta conta = travarConta(numero);
		if (conta.getUsuario().getId().equals(adminId)) {
			throw new RegraDeNegocioException("Você não pode bloquear a própria conta.");
		}
		conta.bloquear();
		registrar(admin, TipoAcaoAdmin.BLOQUEAR, conta, null, motivo);
		notificacoes.contaBloqueada(conta);
		log.info("Conta {} bloqueada pelo administrador {}", conta.getId(), adminId);
		return resumo(conta);
	}

	@Transactional
	public AdminContaResponse desbloquear(Long adminId, String numero, String motivo) {
		Usuario admin = travarAdmin(adminId);
		Conta conta = travarConta(numero);
		conta.desbloquear();
		registrar(admin, TipoAcaoAdmin.DESBLOQUEAR, conta, null, motivo);
		notificacoes.contaDesbloqueada(conta);
		log.info("Conta {} desbloqueada pelo administrador {}", conta.getId(), adminId);
		return resumo(conta);
	}

	@Transactional(readOnly = true)
	public AcoesAdminResponse acoes(int pagina) {
		if (pagina < 1) {
			throw new RequisicaoInvalidaException("A página começa em 1.");
		}
		Page<AcaoAdminResponse> pagina1 = acoes.listar(PageRequest.of(pagina - 1, POR_PAGINA));
		return new AcoesAdminResponse(pagina1.getContent(), pagina, pagina1.getTotalPages());
	}

	// ---------- auxiliares ----------

	private void registrar(Usuario admin, TipoAcaoAdmin tipo, Conta conta, Transacao transacao, String motivo) {
		acoes.save(new AcaoAdmin(admin, tipo, conta, transacao, motivo,
				Instant.now(relogio).truncatedTo(ChronoUnit.MICROS)));
	}

	private static AdminContaResponse resumo(Conta conta) {
		Usuario titular = conta.getUsuario();
		return new AdminContaResponse(conta.getNumero(), titular.getNome(), titular.getEmail(), titular.getCpf(),
				conta.getStatus(), conta.getSaldo(), titular.getCriadoEm(),
				titular.ehAdmin() ? br.com.vintembank.entity.Papel.ADMIN : br.com.vintembank.entity.Papel.CLIENTE);
	}

	private Conta buscarConta(String numero) {
		return contas.buscarComTitular(numero)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada."));
	}

	private Conta travarConta(String numero) {
		Long id = contas.idPorNumero(numero)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada."));
		return contas.travarPorId(id).orElseThrow();
	}

	private Usuario admin(Long adminId) {
		return usuarios.getReferenceById(adminId);
	}

	private Usuario travarAdmin(Long adminId) {
		return usuarios.travarPorId(adminId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + adminId + " não existe."));
	}

}

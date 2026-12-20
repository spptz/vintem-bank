package br.com.vintembank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.ChavePixResponse;
import br.com.vintembank.dto.TitularResponse;
import br.com.vintembank.entity.ChavePix;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.exception.ContaEncerradaException;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.repository.ChavePixRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Cadastro e busca de chaves Pix. A transferência em si fica no TransferenciaService.
 *
 * Nenhum log mostra a chave, que pode ser um CPF, e-mail ou telefone.
 */
@Service
public class PixService {

	/** O mesmo máximo do Pix de verdade para pessoas físicas. */
	public static final int MAXIMO_DE_CHAVES = 5;

	private static final Logger log = LoggerFactory.getLogger(PixService.class);

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final ChavePixRepository chaves;
	private final LimiteDeConsultas limiteDeConsultas;
	private final NotificacaoService notificacoes;
	private final Clock relogio;

	public PixService(UsuarioRepository usuarios, ContaRepository contas, ChavePixRepository chaves,
			LimiteDeConsultas limiteDeConsultas, NotificacaoService notificacoes, Clock relogio) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.chaves = chaves;
		this.limiteDeConsultas = limiteDeConsultas;
		this.notificacoes = notificacoes;
		this.relogio = relogio;
	}

	@Transactional(readOnly = true)
	public List<ChavePixResponse> listar(Long usuarioId) {
		Long contaId = contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		return chaves.findByContaIdOrderById(contaId).stream().map(ChavePixResponse::de).toList();
	}

	/**
	 * Cadastra uma chave. A pessoa escolhe só o tipo: o valor vem do cadastro dela, nunca da requisição.
	 * Se viesse, qualquer um registraria o e-mail de outra pessoa e receberia dinheiro no lugar dela.
	 *
	 * Com o usuário travado, o e-mail e o telefone não mudam no meio, e dois cadastros simultâneos da mesma
	 * pessoa passam um de cada vez, sem furar juntos o máximo de chaves.
	 */
	@Transactional
	public ChavePixResponse cadastrar(Long usuarioId, TipoChavePix tipo) {
		Usuario usuario = travarUsuario(usuarioId);
		Conta conta = contaAberta(usuarioId);
		String valor = switch (tipo) {
		case CPF -> usuario.getCpf();
		case EMAIL -> usuario.getEmail();
		case TELEFONE -> telefoneDe(usuario);
		case ALEATORIA -> UUID.randomUUID().toString();
		};

		chaves.contaDaChave(tipo, valor).ifPresent(dona -> {
			throw new ConflitoException(dona.equals(conta.getId())
					? "Você já cadastrou esta chave."
					: "Esta chave já está cadastrada em outra conta.");
		});
		if (chaves.countByContaId(conta.getId()) >= MAXIMO_DE_CHAVES) {
			throw new RegraDeNegocioException(
					"Você já tem %d chaves, o máximo por conta. Exclua uma para cadastrar outra."
							.formatted(MAXIMO_DE_CHAVES));
		}
		Instant agora = Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
		ChavePix chave = chaves.save(new ChavePix(conta, tipo, valor, agora));
		notificacoes.chavePixCadastrada(conta, tipo);
		log.info("Chave Pix {} cadastrada: conta {}", tipo, conta.getId());
		return ChavePixResponse.de(chave);
	}

	@Transactional
	public void excluir(Long usuarioId, Long chaveId) {
		travarUsuario(usuarioId);
		Conta conta = contaAberta(usuarioId);
		ChavePix chave = chaves.findByIdAndContaId(chaveId, conta.getId())
				.orElseThrow(() -> new RecursoNaoEncontradoException("Chave não encontrada."));
		chaves.delete(chave);
		notificacoes.chavePixExcluida(conta, chave.getTipo());
		log.info("Chave Pix {} excluída: conta {}", chave.getTipo(), conta.getId());
	}

	/** Quem vai receber, para conferir antes de confirmar. */
	@Transactional(readOnly = true)
	public TitularResponse consultar(Long usuarioId, TipoChavePix tipo, String chave) {
		String valor = tipo.normalizar(chave);
		return limiteDeConsultas.buscar(usuarioId, () -> {
			Conta conta = chaves.buscarComTitular(tipo, valor)
					.orElseThrow(() -> new RecursoNaoEncontradoException("Chave Pix não encontrada."))
					.getConta();
			if (conta.getUsuario().getId().equals(usuarioId)) {
				throw new RegraDeNegocioException("Esta chave é sua. Informe a de quem vai receber.");
			}
			conta.garantirQuePodeReceber();
			return TitularResponse.de(conta);
		});
	}

	private static String telefoneDe(Usuario usuario) {
		if (usuario.getTelefone() == null) {
			throw new RegraDeNegocioException("Cadastre um telefone em Dados pessoais antes de usá-lo como chave.");
		}
		return usuario.getTelefone();
	}

	private Usuario travarUsuario(Long usuarioId) {
		return usuarios.travarPorId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " não existe."));
	}

	private Conta contaAberta(Long usuarioId) {
		Conta conta = contas.findByUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		if (conta.estaEncerrada()) {
			throw new ContaEncerradaException();
		}
		return conta;
	}

}

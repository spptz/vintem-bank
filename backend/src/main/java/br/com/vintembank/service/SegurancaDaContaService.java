package br.com.vintembank.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.LoginBloqueadoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.exception.SenhaIncorretaException;
import br.com.vintembank.repository.CategoriaRepository;
import br.com.vintembank.repository.ChavePixRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.ContatoRepository;
import br.com.vintembank.repository.FotoPerfilRepository;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Trocar a senha, sair dos outros dispositivos e encerrar a conta.
 *
 * As três travam primeiro a linha do usuário, como o login e a renovação da sessão também fazem.
 * Com todos na mesma ordem (usuário → conta → tokens), ninguém fica esperando em círculo (deadlock),
 * e nenhuma sessão nova nasce no meio da operação e escapa de ser encerrada.
 *
 * noRollbackFor: quando a senha está errada, o erro é devolvido, mas o contador de tentativas fica salvo.
 */
@Service
public class SegurancaDaContaService {

	private static final Logger log = LoggerFactory.getLogger(SegurancaDaContaService.class);

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final FotoPerfilRepository fotos;
	private final ChavePixRepository chavesPix;
	private final ContatoRepository contatos;
	private final CategoriaRepository categorias;
	private final PasswordEncoder passwordEncoder;
	private final TentativasDeSenha tentativas;
	private final SessaoService sessoes;
	private final NotificacaoService notificacoes;
	private final PushService push;

	public SegurancaDaContaService(UsuarioRepository usuarios, ContaRepository contas,
			FotoPerfilRepository fotos, ChavePixRepository chavesPix, ContatoRepository contatos,
			CategoriaRepository categorias, PasswordEncoder passwordEncoder, TentativasDeSenha tentativas, SessaoService sessoes,
			NotificacaoService notificacoes, PushService push) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.fotos = fotos;
		this.chavesPix = chavesPix;
		this.contatos = contatos;
		this.categorias = categorias;
		this.passwordEncoder = passwordEncoder;
		this.tentativas = tentativas;
		this.sessoes = sessoes;
		this.notificacoes = notificacoes;
		this.push = push;
	}

	/**
	 * Troca a senha e encerra as sessões nos outros dispositivos: se alguém entrou com a senha antiga,
	 * trocá-la só adianta se essa pessoa também sair.
	 *
	 * @param refreshTokenAtual o cookie deste dispositivo, que continua logado (pode ser null)
	 */
	@Transactional(noRollbackFor = { SenhaIncorretaException.class, LoginBloqueadoException.class })
	public void alterarSenha(Long usuarioId, String senhaAtual, String novaSenha, String refreshTokenAtual) {
		Usuario usuario = travar(usuarioId);
		tentativas.conferirSenha(usuario, senhaAtual, "senhaAtual");
		if (passwordEncoder.matches(novaSenha, usuario.getSenhaHash())) {
			throw new RegraDeNegocioException("A nova senha precisa ser diferente da atual.");
		}

		usuario.alterarSenha(passwordEncoder.encode(novaSenha));
		sessoes.encerrarOutras(usuarioId, refreshTokenAtual);
		notificacoes.senhaAlterada(contas.findByUsuarioId(usuarioId).orElseThrow());
		log.info("Senha alterada: usuário {}", usuarioId);
	}

	@Transactional
	public void encerrarOutrasSessoes(Long usuarioId, String refreshTokenAtual) {
		travar(usuarioId);
		sessoes.encerrarOutras(usuarioId, refreshTokenAtual);
		log.info("Outras sessões encerradas: usuário {}", usuarioId);
	}

	/**
	 * Encerra a conta e mantém o histórico, que também pertence a quem recebeu ou enviou dinheiro.
	 * A foto é apagada: só o dono a via, e ele não entra mais. Não há motivo para guardá-la.
	 * As chaves Pix também: a conta não recebe mais, e o telefone pode um dia ser de outro cliente.
	 * E os contatos que ela salvou, que são dados de terceiros, e as categorias e os avisos, que só ela via.
	 *
	 * A conta é travada antes de olhar o saldo. Uma transferência chegando no mesmo instante acontece
	 * antes (e o saldo deixa de ser zero) ou depois (e é recusada, porque a conta já está encerrada).
	 */
	@Transactional(noRollbackFor = { SenhaIncorretaException.class, LoginBloqueadoException.class })
	public void encerrarConta(Long usuarioId, String senha) {
		Usuario usuario = travar(usuarioId);
		tentativas.conferirSenha(usuario, senha, "senha");
		Conta conta = contas.travarPorUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));

		conta.encerrar();
		usuario.registrarFoto(null);
		fotos.deleteById(usuarioId);
		chavesPix.deleteByContaId(conta.getId());
		contatos.deleteByContaId(conta.getId());
		categorias.apagarDaConta(conta.getId());
		notificacoes.apagarDaConta(conta.getId());
		push.apagarDaConta(conta.getId());
		sessoes.encerrarTodas(usuarioId);
		log.info("Conta encerrada: usuário {}, conta {}", usuarioId, conta.getId());
	}

	private Usuario travar(Long usuarioId) {
		return usuarios.travarPorId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " não existe."));
	}

}

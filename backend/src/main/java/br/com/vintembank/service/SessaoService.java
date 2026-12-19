package br.com.vintembank.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.config.SessaoProperties;
import br.com.vintembank.entity.RefreshToken;
import br.com.vintembank.exception.SessaoInvalidaException;
import br.com.vintembank.exception.RenovacaoConcorrenteException;
import br.com.vintembank.repository.RefreshTokenRepository;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Sessões com refresh token e rotação.
 *
 * - Cada login começa uma sessão ("família") e recebe um refresh token.
 * - Cada renovação troca o token por um novo, e o antigo fica marcado como usado.
 * - Um token usado que aparece de novo, fora da janela de tolerância, significa que alguém tem uma cópia:
 *   a sessão inteira é revogada, e tanto o dono quanto quem copiou precisam entrar de novo com a senha.
 */
@Service
public class SessaoService {

	private static final Logger log = LoggerFactory.getLogger(SessaoService.class);
	private static final SecureRandom ALEATORIO = new SecureRandom();

	private final RefreshTokenRepository tokens;
	private final UsuarioRepository usuarios;
	private final SessaoProperties regras;
	private final Clock relogio;

	public SessaoService(RefreshTokenRepository tokens, UsuarioRepository usuarios, SessaoProperties regras,
			Clock relogio) {
		this.tokens = tokens;
		this.usuarios = usuarios;
		this.regras = regras;
		this.relogio = relogio;
	}

	/** Um refresh token recém-emitido: o valor (vai no cookie) e por quanto tempo ele vale. */
	public record NovoRefreshToken(String valor, Duration validade) {

		@Override
		public String toString() {
			return "NovoRefreshToken[validade=" + validade + "]";
		}

	}

	public record Renovacao(Long usuarioId, NovoRefreshToken novoToken) {
	}

	/** Começa uma sessão nova, no login ou no cadastro. */
	@Transactional
	public NovoRefreshToken iniciar(Long usuarioId) {
		Instant agora = agora();
		return emitir(usuarioId, UUID.randomUUID().toString(), agora, agora.plus(regras.duracaoMaxima()));
	}

	/**
	 * Troca um refresh token válido por um novo (rotação).
	 *
	 * Trava o usuário antes do token, a mesma ordem de quem troca a senha ou sai de todos os dispositivos.
	 * Na ordem contrária, as duas operações poderiam ficar uma esperando a outra (deadlock): gravar o token
	 * novo também precisa da linha do usuário, por causa da chave estrangeira.
	 *
	 * noRollbackFor: quando detectamos reuso, revogamos a sessão e depois lançamos a exceção.
	 * Sem isto, a exceção desfaria a revogação.
	 */
	@Transactional(noRollbackFor = SessaoInvalidaException.class)
	public Renovacao renovar(String tokenRecebido) {
		Instant agora = agora();
		String hash = hash(tokenRecebido);
		tokens.usuarioIdPorHash(hash).flatMap(usuarios::travarPorId).orElseThrow(SessaoInvalidaException::new);
		RefreshToken atual = tokens.travarPorHash(hash).orElseThrow(SessaoInvalidaException::new);

		if (atual.foiRevogado()) {
			throw new SessaoInvalidaException();
		}
		if (atual.foiUsado()) {
			if (agora.isBefore(atual.getUsadoEm().plus(regras.janelaDeReuso()))) {
				throw new RenovacaoConcorrenteException();
			}
			tokens.revogarFamilia(atual.getFamilia(), agora);
			log.warn("Refresh token reusado: sessão do usuário {} revogada por segurança", atual.getUsuarioId());
			throw new SessaoInvalidaException();
		}
		if (atual.expirou(agora)) {
			throw new SessaoInvalidaException();
		}

		atual.marcarComoUsado(agora);
		NovoRefreshToken novo = emitir(atual.getUsuarioId(), atual.getFamilia(), agora, atual.getSessaoExpiraEm());
		return new Renovacao(atual.getUsuarioId(), novo);
	}

	/** Logout: revoga a sessão a que o token pertence. Token desconhecido não dá erro (logout é idempotente). */
	@Transactional
	public void encerrar(String tokenRecebido) {
		tokens.findByHashToken(hash(tokenRecebido))
				.ifPresent(token -> tokens.revogarFamilia(token.getFamilia(), agora()));
	}

	/**
	 * Encerra as sessões do usuário, menos a do token recebido.
	 * Se o token faltar ou for de outra pessoa, não há o que poupar: todas são encerradas.
	 * Quem chama precisa ter travado o usuário.
	 */
	@Transactional
	public void encerrarOutras(Long usuarioId, String tokenAtual) {
		Optional<RefreshToken> atual = tokenAtual == null
				? Optional.empty()
				: tokens.findByHashToken(hash(tokenAtual)).filter(token -> token.getUsuarioId().equals(usuarioId));
		atual.ifPresentOrElse(
				token -> tokens.revogarOutrasFamilias(usuarioId, token.getFamilia(), agora()),
				() -> encerrarTodas(usuarioId));
	}

	@Transactional
	public void encerrarTodas(Long usuarioId) {
		tokens.revogarTodas(usuarioId, agora());
	}

	private NovoRefreshToken emitir(Long usuarioId, String familia, Instant agora, Instant fimDaSessao) {
		String valor = gerarValor();
		Instant expiraEm = menor(agora.plus(regras.inatividade()), fimDaSessao);
		tokens.save(new RefreshToken(usuarioId, familia, hash(valor), agora, expiraEm, fimDaSessao));
		return new NovoRefreshToken(valor, Duration.between(agora, expiraEm));
	}

	/** 32 bytes aleatórios (256 bits) em Base64 próprio para URL: impossível de adivinhar. */
	private static String gerarValor() {
		byte[] bytes = new byte[32];
		ALEATORIO.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/**
	 * SHA-256 do token. Diferente de senha, aqui não precisa de BCrypt: o token já tem 256 bits
	 * aleatórios, então não há como testar valores um a um. E o SHA-256 permite buscar pelo hash.
	 */
	static String hash(String valor) {
		try {
			byte[] resumo = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(resumo);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 indisponível", e);
		}
	}

	private Instant agora() {
		return Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
	}

	private static Instant menor(Instant a, Instant b) {
		return a.isBefore(b) ? a : b;
	}

}

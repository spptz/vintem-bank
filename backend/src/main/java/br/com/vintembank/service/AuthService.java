package br.com.vintembank.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.config.LoginProperties;
import br.com.vintembank.dto.AuthResponse;
import br.com.vintembank.dto.CadastroRequest;
import br.com.vintembank.dto.ContaResponse;
import br.com.vintembank.dto.LoginRequest;
import br.com.vintembank.dto.UsuarioResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.exception.ContaEncerradaException;
import br.com.vintembank.exception.LoginBloqueadoException;
import br.com.vintembank.exception.SessaoInvalidaException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.UsuarioRepository;
import br.com.vintembank.service.SessaoService.Renovacao;
import br.com.vintembank.service.TokenService.TokenGerado;
import br.com.vintembank.util.Normalizacao;

@Service
public class AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	/** Com 1 milhão de números possíveis, uma colisão é rara. Dez tentativas seguidas é praticamente impossível. */
	private static final int TENTATIVAS_PARA_GERAR_NUMERO = 10;

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final TokenService tokenService;
	private final GeradorNumeroConta geradorNumeroConta;
	private final LoginProperties limiteDeLogin;
	private final SessaoService sessoes;

	public AuthService(UsuarioRepository usuarios, ContaRepository contas, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, TokenService tokenService,
			GeradorNumeroConta geradorNumeroConta, LoginProperties limiteDeLogin, SessaoService sessoes) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.tokenService = tokenService;
		this.geradorNumeroConta = geradorNumeroConta;
		this.limiteDeLogin = limiteDeLogin;
		this.sessoes = sessoes;
	}

	/**
	 * Cria o usuário e a conta dele na mesma transação: se a conta falhar, o usuário também não é salvo.
	 * As verificações de CPF e e-mail repetidos dão uma mensagem clara. Se dois cadastros iguais chegarem
	 * ao mesmo tempo, o UNIQUE do banco barra o segundo e o TratadorDeErros devolve 409.
	 */
	@Transactional
	public Autenticacao cadastrar(CadastroRequest pedido) {
		String cpf = Normalizacao.somenteDigitos(pedido.cpf());
		String email = Normalizacao.email(pedido.email());

		if (usuarios.existsByCpf(cpf)) {
			throw new ConflitoException("Já existe uma conta com este CPF.");
		}
		if (usuarios.existsByEmail(email)) {
			throw new ConflitoException("Já existe uma conta com este e-mail.");
		}

		String senhaHash = passwordEncoder.encode(pedido.senha());
		Usuario usuario = usuarios.save(new Usuario(pedido.nome(), cpf, email, senhaHash));
		Conta conta = contas.save(new Conta(usuario, gerarNumeroLivre()));

		log.info("Novo cadastro: usuário {}, conta {}", usuario.getId(), conta.getId());
		return new Autenticacao(responder(usuario, conta), sessoes.iniciar(usuario.getId()));
	}

	/**
	 * Login com limite de tentativas.
	 *
	 * 1. Trava a linha do usuário (SELECT ... FOR UPDATE). Tentativas simultâneas para o mesmo usuário
	 *    passam uma de cada vez, então ninguém consegue disparar 100 senhas antes de o contador subir.
	 * 2. Se o login está bloqueado, recusa sem nem conferir a senha.
	 * 3. O AuthenticationManager confere a senha. Usuário inexistente e senha errada dão a mesma
	 *    BadCredentialsException, no mesmo tempo, para ninguém descobrir quem tem cadastro.
	 * 4. Senha errada soma 1 no contador; ao atingir o limite, bloqueia. Senha certa zera o contador.
	 *
	 * noRollbackFor: por padrão, uma exceção desfaz a transação, e o +1 no contador se perderia.
	 * Aqui queremos o contrário: salvar o contador e só então devolver o erro.
	 */
	@Transactional(noRollbackFor = { BadCredentialsException.class, LoginBloqueadoException.class })
	public Autenticacao login(LoginRequest pedido) {
		Instant agora = Instant.now();
		Optional<Usuario> encontrado = usuarios.travarPorIdentificador(pedido.identificador());

		if (encontrado.isPresent() && encontrado.get().loginBloqueado(agora)) {
			throw new LoginBloqueadoException(Duration.between(agora, encontrado.get().getBloqueadoAte()));
		}

		try {
			authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(pedido.identificador(), pedido.senha()));
		} catch (BadCredentialsException senhaErrada) {
			encontrado.ifPresent(usuario -> registrarFalha(usuario, agora));
			throw senhaErrada;
		}

		// Se a autenticação passou, o usuário existe e já está travado nesta transação.
		Usuario usuario = encontrado.orElseThrow();
		Conta conta = contas.findByUsuarioId(usuario.getId()).orElseThrow();
		// Só depois de conferir a senha: quem não sabe a senha não descobre que a conta foi encerrada.
		// Conta BLOQUEADA entra normalmente, para consultar; o bloqueio vale para movimentar dinheiro.
		if (conta.estaEncerrada()) {
			throw new ContaEncerradaException();
		}
		usuario.registrarLoginComSucesso();

		log.info("Login do usuário {}", usuario.getId());
		return new Autenticacao(responder(usuario, conta), sessoes.iniciar(usuario.getId()));
	}

	/**
	 * Troca o refresh token por um par novo (token de acesso + refresh token).
	 * Devolve também os dados do usuário e da conta: o front usa isto para restaurar a sessão
	 * quando a página é recarregada (o token de acesso fica só na memória e se perde no F5).
	 */
	@Transactional(noRollbackFor = SessaoInvalidaException.class)
	public Autenticacao renovar(String refreshToken) {
		Renovacao renovacao = sessoes.renovar(refreshToken);
		Usuario usuario = usuarios.findById(renovacao.usuarioId()).orElseThrow(SessaoInvalidaException::new);
		Conta conta = contas.findByUsuarioId(usuario.getId()).orElseThrow();
		if (conta.estaEncerrada()) {
			sessoes.encerrar(renovacao.novoToken().valor());
			throw new SessaoInvalidaException();
		}
		return new Autenticacao(responder(usuario, conta), renovacao.novoToken());
	}

	@Transactional
	public void sair(String refreshToken) {
		sessoes.encerrar(refreshToken);
	}

	private void registrarFalha(Usuario usuario, Instant agora) {
		boolean bloqueou = usuario.registrarFalhaDeLogin(agora,
				limiteDeLogin.tentativasMaximas(), limiteDeLogin.tempoDeBloqueio());
		if (bloqueou) {
			log.warn("Login do usuário {} bloqueado por {} após {} senhas erradas", usuario.getId(),
					limiteDeLogin.tempoDeBloqueio(), limiteDeLogin.tentativasMaximas());
			throw new LoginBloqueadoException(limiteDeLogin.tempoDeBloqueio());
		}
	}

	private String gerarNumeroLivre() {
		for (int tentativa = 0; tentativa < TENTATIVAS_PARA_GERAR_NUMERO; tentativa++) {
			String numero = geradorNumeroConta.gerar();
			if (!contas.existsByNumero(numero)) {
				return numero;
			}
		}
		throw new IllegalStateException("Não foi possível gerar um número de conta livre.");
	}

	private AuthResponse responder(Usuario usuario, Conta conta) {
		TokenGerado token = tokenService.gerar(usuario.getId());
		return new AuthResponse(token.valor(), "Bearer", token.expiraEm(),
				UsuarioResponse.de(usuario), ContaResponse.de(conta));
	}

}

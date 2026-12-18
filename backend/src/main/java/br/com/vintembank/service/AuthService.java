package br.com.vintembank.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.AuthResponse;
import br.com.vintembank.dto.CadastroRequest;
import br.com.vintembank.dto.ContaResponse;
import br.com.vintembank.dto.LoginRequest;
import br.com.vintembank.dto.UsuarioResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.UsuarioRepository;
import br.com.vintembank.service.TokenService.TokenGerado;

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

	public AuthService(UsuarioRepository usuarios, ContaRepository contas, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, TokenService tokenService,
			GeradorNumeroConta geradorNumeroConta) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.tokenService = tokenService;
		this.geradorNumeroConta = geradorNumeroConta;
	}

	/**
	 * Cria o usuário e a conta dele na mesma transação: se a conta falhar, o usuário também não é salvo.
	 * As verificações de CPF e e-mail repetidos dão uma mensagem clara. Se dois cadastros iguais chegarem
	 * ao mesmo tempo, o UNIQUE do banco barra o segundo e o TratadorDeErros devolve 409.
	 */
	@Transactional
	public AuthResponse cadastrar(CadastroRequest pedido) {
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
		return responder(usuario, conta);
	}

	/**
	 * O AuthenticationManager busca o usuário (UsuarioDetailsService) e compara a senha com o hash.
	 * Se o usuário não existe ou a senha está errada, ele lança BadCredentialsException nos dois casos,
	 * e ainda gasta o mesmo tempo, para ninguém descobrir pelo tempo de resposta quem tem cadastro.
	 */
	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest pedido) {
		Authentication autenticacao = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(pedido.identificador(), pedido.senha()));

		Long usuarioId = Long.valueOf(autenticacao.getName());
		Usuario usuario = usuarios.findById(usuarioId).orElseThrow();
		Conta conta = contas.findByUsuarioId(usuarioId).orElseThrow();

		log.info("Login do usuário {}", usuarioId);
		return responder(usuario, conta);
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

package br.com.vintembank.service;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.entity.ChavePix;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.repository.ChavePixRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Uma conta que só recebe, para quem visita o site testar uma transferência sem precisar criar duas contas.
 * Um ApplicationRunner roda uma vez, quando a API termina de subir.
 *
 * Ninguém entra nela: a senha é sorteada e descartada aqui mesmo. Se fosse uma conta com senha pública,
 * o primeiro visitante poderia trocar o nome, a senha ou encerrá-la, e os próximos achariam a conta estragada.
 */
@Component
@ConditionalOnBooleanProperty("vintem.conta-de-demonstracao")
public class ContaDeDemonstracao implements ApplicationRunner {

	/** O front sugere este número na tela de transferir (frontend/src/util/conta.ts). */
	public static final String NUMERO = "123456-0";

	/** O e-mail dela, que também é a chave Pix. ".invalid" é reservado: nunca será o e-mail de alguém. */
	public static final String CHAVE_PIX = "demonstracao@vintem.invalid";

	/** O cadastro recusa este CPF, então ele nunca entra em conflito com o de um visitante. */
	private static final String CPF = "00000000000";

	private static final Logger log = LoggerFactory.getLogger(ContaDeDemonstracao.class);

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final ChavePixRepository chaves;
	private final PasswordEncoder passwordEncoder;

	public ContaDeDemonstracao(UsuarioRepository usuarios, ContaRepository contas, ChavePixRepository chaves,
			PasswordEncoder passwordEncoder) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.chaves = chaves;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments argumentos) {
		if (contas.existsByNumero(NUMERO) || usuarios.existsByCpf(CPF)) {
			cadastrarChavePix(); // a conta já existe, de uma subida anterior à do Pix
			return;
		}
		String senhaQueNinguemSabe = passwordEncoder.encode(UUID.randomUUID().toString());
		Usuario usuario = usuarios.save(
				new Usuario("Conta de Demonstração", CPF, CHAVE_PIX, senhaQueNinguemSabe));
		contas.save(new Conta(usuario, NUMERO));
		cadastrarChavePix();
		log.info("Conta de demonstração criada: {}", NUMERO);
	}

	private void cadastrarChavePix() {
		contas.buscarComTitular(NUMERO)
				.filter(conta -> conta.getUsuario().getCpf().equals(CPF))
				.filter(conta -> !chaves.existsByContaIdAndTipo(conta.getId(), TipoChavePix.EMAIL))
				.ifPresent(conta -> chaves.save(new ChavePix(conta, TipoChavePix.EMAIL, CHAVE_PIX, Instant.now())));
	}

}

package br.com.vintembank.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Usuario;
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

	/** O cadastro recusa este CPF, então ele nunca entra em conflito com o de um visitante. */
	private static final String CPF = "00000000000";

	private static final Logger log = LoggerFactory.getLogger(ContaDeDemonstracao.class);

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final PasswordEncoder passwordEncoder;

	public ContaDeDemonstracao(UsuarioRepository usuarios, ContaRepository contas, PasswordEncoder passwordEncoder) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments argumentos) {
		if (contas.existsByNumero(NUMERO) || usuarios.existsByCpf(CPF)) {
			return; // já foi criada numa subida anterior
		}
		String senhaQueNinguemSabe = passwordEncoder.encode(UUID.randomUUID().toString());
		// ".invalid" é um domínio reservado: nunca será o e-mail de alguém.
		Usuario usuario = usuarios.save(
				new Usuario("Conta de Demonstração", CPF, "demonstracao@vintem.invalid", senhaQueNinguemSabe));
		contas.save(new Conta(usuario, NUMERO));
		log.info("Conta de demonstração criada: {}", NUMERO);
	}

}

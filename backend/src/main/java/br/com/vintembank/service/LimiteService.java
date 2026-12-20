package br.com.vintembank.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.config.LimiteDiarioProperties;
import br.com.vintembank.dto.LimitesResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.ContaEncerradaException;
import br.com.vintembank.exception.LoginBloqueadoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.exception.SenhaIncorretaException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.UsuarioRepository;
import br.com.vintembank.util.Dinheiro;

@Service
public class LimiteService {

	private static final Logger log = LoggerFactory.getLogger(LimiteService.class);

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final LimiteDeTransferencia limites;
	private final LimiteDiarioProperties regras;
	private final TentativasDeSenha tentativas;
	private final NotificacaoService notificacoes;
	private final Clock relogio;

	public LimiteService(UsuarioRepository usuarios, ContaRepository contas, LimiteDeTransferencia limites,
			LimiteDiarioProperties regras, TentativasDeSenha tentativas, NotificacaoService notificacoes,
			Clock relogio) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.limites = limites;
		this.regras = regras;
		this.tentativas = tentativas;
		this.notificacoes = notificacoes;
		this.relogio = relogio;
	}

	@Transactional(readOnly = true)
	public LimitesResponse consultar(Long usuarioId) {
		Conta conta = contas.findByUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		return responder(conta, agora());
	}

	/**
	 * Diminuir vale na hora e não pede nada: é sempre a opção mais segura.
	 *
	 * Aumentar pede a senha e só vale depois da espera. Quem pegou um celular desbloqueado, ou até descobriu
	 * a senha, não consegue aumentar o limite e esvaziar a conta em seguida; o dono tem tempo de perceber.
	 * Informar um valor até o limite atual cancela um aumento que ainda não vale.
	 */
	@Transactional(noRollbackFor = { SenhaIncorretaException.class, LoginBloqueadoException.class })
	public LimitesResponse alterar(Long usuarioId, BigDecimal pedido, String senhaAtual) {
		BigDecimal valor = pedido.setScale(2, RoundingMode.UNNECESSARY);
		if (valor.compareTo(regras.maximo()) > 0) {
			throw new RegraDeNegocioException("O limite máximo é de " + Dinheiro.formatar(regras.maximo()) + ".");
		}
		// Usuário antes da conta, a mesma ordem de travas do resto do sistema.
		Usuario usuario = usuarios.travarPorId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " não existe."));
		Conta conta = contas.travarPorUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		if (conta.estaEncerrada()) {
			throw new ContaEncerradaException();
		}

		Instant agora = agora();
		if (valor.compareTo(conta.limiteDiarioEm(agora)) > 0) {
			if (senhaAtual == null || senhaAtual.isBlank()) {
				throw new RequisicaoInvalidaException("Informe a senha para aumentar o limite.");
			}
			tentativas.conferirSenha(usuario, senhaAtual, "senhaAtual");
		}
		conta.definirLimiteDiario(valor, agora, regras.esperaParaAumentar());
		notificacoes.aumentoDeLimiteCancelado(conta); // o que estava esperando, se havia, perdeu a vez
		conta.aumentoPendenteEm(agora)
				.ifPresent(valeEm -> notificacoes.aumentoDeLimitePedido(conta, valor, valeEm));
		log.info("Limite diário alterado: conta {}", conta.getId());
		return responder(conta, agora);
	}

	private LimitesResponse responder(Conta conta, Instant agora) {
		return LimitesResponse.de(conta, limites.situacao(conta, agora), regras.maximo(), agora);
	}

	private Instant agora() {
		return Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
	}

}

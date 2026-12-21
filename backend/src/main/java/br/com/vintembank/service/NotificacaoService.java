package br.com.vintembank.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.config.NotificacoesProperties;
import br.com.vintembank.config.VintemProperties;
import br.com.vintembank.dto.NaoLidasResponse;
import br.com.vintembank.dto.NotificacaoResponse;
import br.com.vintembank.dto.NotificacoesResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Notificacao;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.entity.TipoNotificacao;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LinhaDeNotificacao;
import br.com.vintembank.repository.NotificacaoRepository;
import br.com.vintembank.util.Aparelho;

/**
 * Os avisos do sininho.
 *
 * Os métodos que criam avisos são MANDATORY: só funcionam dentro de uma transação já aberta, a da operação.
 * Se alguém os chamar de fora, dá erro na hora, em vez de gravar um aviso que não tem mais volta.
 */
@Service
public class NotificacaoService {

	private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);

	private static final int POR_PAGINA = 20;

	private final NotificacaoRepository notificacoes;
	private final ContaRepository contas;
	private final NotificacoesProperties regras;
	private final DateTimeFormatter diaEHora;
	private final ApplicationEventPublisher eventos;
	private final Clock relogio;

	public NotificacaoService(NotificacaoRepository notificacoes, ContaRepository contas,
			NotificacoesProperties regras, VintemProperties geral, ApplicationEventPublisher eventos, Clock relogio) {
		this.notificacoes = notificacoes;
		this.contas = contas;
		this.regras = regras;
		this.diaEHora = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm").withZone(geral.fusoHorario());
		this.eventos = eventos;
		this.relogio = relogio;
	}

	// ---------- criar ----------

	@Transactional(propagation = Propagation.MANDATORY)
	public void dinheiroRecebido(Transacao transacao) {
		notificacoes.save(Notificacao.dinheiroRecebido(transacao));
		eventos.publishEvent(new NotificacaoCriada());
	}

	/** @param userAgent como o navegador se apresentou; pode ser null */
	@Transactional(propagation = Propagation.MANDATORY)
	public void novoLogin(Conta conta, String userAgent) {
		avisar(conta, TipoNotificacao.NOVO_LOGIN, Aparelho.descrever(userAgent));
	}

	/** Os dois lados de um estorno: quem recebe o dinheiro de volta e quem o devolve. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void estorno(Transacao estorno) {
		notificacoes.save(Notificacao.deDinheiro(estorno.getContaDestino(), TipoNotificacao.ESTORNO_RECEBIDO, estorno));
		notificacoes.save(Notificacao.deDinheiro(estorno.getContaOrigem(), TipoNotificacao.ESTORNO_DEBITADO, estorno));
		eventos.publishEvent(new NotificacaoCriada());
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void contaBloqueada(Conta conta) {
		avisar(conta, TipoNotificacao.CONTA_BLOQUEADA, null);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void contaDesbloqueada(Conta conta) {
		avisar(conta, TipoNotificacao.CONTA_DESBLOQUEADA, null);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void senhaAlterada(Conta conta) {
		avisar(conta, TipoNotificacao.SENHA_ALTERADA, null);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void emailAlterado(Conta conta) {
		avisar(conta, TipoNotificacao.EMAIL_ALTERADO, null);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void chavePixCadastrada(Conta conta, TipoChavePix tipo) {
		avisar(conta, TipoNotificacao.CHAVE_PIX_CADASTRADA, nome(tipo));
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void chavePixExcluida(Conta conta, TipoChavePix tipo) {
		avisar(conta, TipoNotificacao.CHAVE_PIX_EXCLUIDA, nome(tipo));
	}

	/**
	 * Dois avisos de uma vez: o do pedido, agora, e o de que o limite aumentou, com data no futuro. Ele fica
	 * escondido até a hora chegar, então nenhuma tarefa precisa acordar para enviá-lo.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void aumentoDeLimitePedido(Conta conta, BigDecimal novoLimite, Instant valeEm) {
		notificacoes.save(Notificacao.deSeguranca(conta, TipoNotificacao.AUMENTO_DE_LIMITE_PEDIDO, novoLimite,
				diaEHora.format(valeEm), agora()));
		eventos.publishEvent(new NotificacaoCriada()); // o do limite aumentado sai pela rodada de cada minuto
		notificacoes.save(Notificacao.deSeguranca(conta, TipoNotificacao.LIMITE_AUMENTADO, novoLimite, null, valeEm));
	}

	/** O aumento que estava esperando não vai mais acontecer (foi cancelado ou trocado por outro). */
	@Transactional(propagation = Propagation.MANDATORY)
	public void aumentoDeLimiteCancelado(Conta conta) {
		notificacoes.apagarFuturas(conta.getId(), TipoNotificacao.LIMITE_AUMENTADO, agora());
	}

	private void avisar(Conta conta, TipoNotificacao tipo, String detalhe) {
		notificacoes.save(Notificacao.deSeguranca(conta, tipo, null, detalhe, agora()));
		eventos.publishEvent(new NotificacaoCriada());
	}

	private static String nome(TipoChavePix tipo) {
		return switch (tipo) {
		case CPF -> "CPF";
		case EMAIL -> "e-mail";
		case TELEFONE -> "celular";
		case ALEATORIA -> "aleatória";
		};
	}

	// ---------- ler ----------

	@Transactional(readOnly = true)
	public NotificacoesResponse listar(Long usuarioId, int pagina) {
		if (pagina < 1) {
			throw new RequisicaoInvalidaException("A página começa em 1.");
		}
		Long contaId = contaDe(usuarioId);
		Instant agora = agora();
		Page<LinhaDeNotificacao> linhas = notificacoes.listar(contaId, agora, PageRequest.of(pagina - 1, POR_PAGINA));
		return new NotificacoesResponse(linhas.stream().map(NotificacaoResponse::de).toList(), pagina,
				linhas.getTotalPages(), notificacoes.contarNaoLidas(contaId, agora));
	}

	@Transactional(readOnly = true)
	public NaoLidasResponse contarNaoLidas(Long usuarioId) {
		return new NaoLidasResponse(notificacoes.contarNaoLidas(contaDe(usuarioId), agora()));
	}

	/** Todas, para o usuário baixar junto com os próprios dados. */
	@Transactional(readOnly = true)
	public List<NotificacaoResponse> todas(Long contaId) {
		return notificacoes.listar(contaId, agora(), Pageable.unpaged()).map(NotificacaoResponse::de).getContent();
	}

	/**
	 * READ_COMMITTED: no nível padrão do MySQL, este UPDATE travaria também os espaços entre as linhas, e uma
	 * transferência que quisesse avisar a mesma conta esperaria à toa.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void marcarComoLidas(Long usuarioId, Long ate) {
		notificacoes.marcarComoLidas(contaDe(usuarioId), ate, agora());
	}

	// ---------- apagar ----------

	@Transactional(propagation = Propagation.MANDATORY)
	public void apagarDaConta(Long contaId) {
		notificacoes.apagarDaConta(contaId);
	}

	/** Toda madrugada, quando quase ninguém está usando. Se a API estiver fora do ar, a próxima resolve. */
	@Scheduled(cron = "0 30 4 * * *", zone = "${vintem.fuso-horario}")
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void apagarAntigas() {
		int apagadas = notificacoes.apagarAnterioresA(agora().minus(regras.guardarPor()));
		if (apagadas > 0) {
			log.info("Avisos antigos apagados: {}", apagadas);
		}
	}

	private Long contaDe(Long usuarioId) {
		return contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
	}

	private Instant agora() {
		return Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
	}

}

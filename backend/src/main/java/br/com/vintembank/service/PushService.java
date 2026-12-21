package br.com.vintembank.service;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.vintembank.config.PushProperties;
import br.com.vintembank.dto.NotificacaoResponse;
import br.com.vintembank.entity.InscricaoPush;
import br.com.vintembank.exception.ContaEncerradaException;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.push.ChavesEc;
import br.com.vintembank.push.CriptografiaWebPush;
import br.com.vintembank.push.Vapid;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.InscricaoPushRepository;
import br.com.vintembank.repository.LinhaDeNotificacao;
import br.com.vintembank.repository.LinhaParaPush;
import br.com.vintembank.repository.NotificacaoRepository;
import br.com.vintembank.util.Dinheiro;
import tools.jackson.databind.json.JsonMapper;

/**
 * Leva os avisos aos aparelhos (Web Push), mesmo com o site fechado.
 *
 * O aviso é gravado na transação da operação, já marcado como "push pendente". O envio vem depois:
 * - assim que a transação é confirmada, numa outra thread (@Async), para a transferência não esperar a Apple;
 * - e a cada minuto, para os avisos com data no futuro que chegaram à hora deles.
 * Um aviso desfeito junto com a operação nunca chega a ser enviado.
 *
 * É o melhor esforço: se um serviço de push estiver fora do ar, o aviso continua no sininho do site.
 */
@Service
public class PushService {

	private static final Logger log = LoggerFactory.getLogger(PushService.class);

	/** Cada aparelho pode ser um celular, um computador, um tablet... Mais do que isto, sai o mais antigo. */
	static final int MAXIMO_DE_APARELHOS = 10;

	/** Quantos avisos cada rodada pega. O que sobrar fica para a próxima. */
	private static final int POR_RODADA = 100;

	/** Um aviso que deveria ter saído há mais tempo que isto (a API ficou fora do ar) já não é novidade. */
	private static final Duration ATRASO_MAXIMO = Duration.ofHours(1);

	/** Quanto tempo o serviço de push guarda o aviso se o aparelho estiver desligado. */
	private static final Duration GUARDAR_NO_SERVICO = Duration.ofHours(24);

	private final PushProperties regras;
	private final Optional<Vapid> vapid;
	private final InscricaoPushRepository inscricoes;
	private final NotificacaoRepository notificacoes;
	private final ContaRepository contas;
	private final TransactionTemplate transacao;
	private final JsonMapper json;
	private final Clock relogio;
	private final HttpClient http;

	public PushService(PushProperties regras, InscricaoPushRepository inscricoes, NotificacaoRepository notificacoes,
			ContaRepository contas, TransactionTemplate transacao, JsonMapper json, Clock relogio) {
		this.regras = regras;
		// Chave inválida derruba a API na subida, com a explicação, em vez de falhar quieta a cada envio.
		this.vapid = regras.ativo()
				? Optional.of(new Vapid(regras.chavePublica(), regras.chavePrivada(), regras.contato()))
				: Optional.empty();
		this.inscricoes = inscricoes;
		this.notificacoes = notificacoes;
		this.contas = contas;
		this.transacao = transacao;
		this.json = json;
		this.relogio = relogio;
		HttpClient.Builder cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
				.followRedirects(HttpClient.Redirect.NEVER);
		// Pelo proxy, o pedido vira um túnel HTTPS (CONNECT): o proxy vê só o nome do serviço, nunca o conteúdo.
		regras.enderecoDoProxy().ifPresent(proxy -> cliente.proxy(ProxySelector.of(proxy)));
		this.http = cliente.build();
		if (vapid.isEmpty()) {
			log.info("Push desligado: faltam as chaves VAPID");
		}
	}

	public String chavePublica() {
		return vapid.map(Vapid::publica)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Os avisos no aparelho não estão disponíveis."));
	}

	// ---------- inscrições ----------

	@Transactional
	public void inscrever(Long usuarioId, String endpoint, String p256dh, String auth) {
		chavePublica(); // desligado: 404
		URI endereco = endereco(endpoint)
				.filter(regras::permite)
				.orElseThrow(() -> new RequisicaoInvalidaException("Este endereço não é de um serviço de push conhecido."));
		conferirChaves(p256dh, auth);

		Long contaId = contaAberta(usuarioId);
		inscricoes.salvar(contaId, endereco.toString(), SessaoService.hash(endpoint), p256dh, auth, agora());
		List<Long> ids = inscricoes.idsDaConta(contaId);
		if (ids.size() > MAXIMO_DE_APARELHOS) {
			inscricoes.apagar(ids.subList(MAXIMO_DE_APARELHOS, ids.size()));
		}
		log.info("Aparelho inscrito para avisos: conta {}", contaId);
	}

	/** Cancelar o que não existe não é erro: o resultado que a pessoa queria já é esse. */
	@Transactional
	public void cancelar(Long usuarioId, String endpoint) {
		contas.idPorUsuario(usuarioId).ifPresent(contaId -> inscricoes.apagar(contaId, SessaoService.hash(endpoint)));
	}

	@Transactional
	public void apagarDaConta(Long contaId) {
		inscricoes.apagarDaConta(contaId);
	}

	// ---------- envio ----------

	@Async
	@TransactionalEventListener
	public void aoCriarNotificacao(NotificacaoCriada evento) {
		enviarPendentes();
	}

	/**
	 * Reserva os avisos pendentes numa transação curta e envia depois, já fora dela: uma conexão com o banco
	 * não fica presa esperando a Apple responder. Duas rodadas ao mesmo tempo não pegam o mesmo aviso
	 * (SKIP LOCKED), então ninguém recebe o mesmo aviso duas vezes.
	 */
	@Scheduled(fixedDelayString = "${vintem.push.intervalo:60s}", initialDelayString = "${vintem.push.intervalo:60s}")
	public void enviarPendentes() {
		if (vapid.isEmpty()) {
			return;
		}
		List<Envio> envios;
		do {
			envios = transacao.execute(status -> reservar());
			envios.forEach(this::enviar);
		} while (envios.size() == POR_RODADA);
	}

	private record Envio(InscricaoPush inscricao, byte[] mensagem) {
	}

	private List<Envio> reservar() {
		Instant agora = agora();
		List<Long> ids = notificacoes.reservarParaPush(agora, POR_RODADA);
		if (ids.isEmpty()) {
			return List.of();
		}
		notificacoes.marcarPushFeito(ids);
		List<LinhaParaPush> avisos = notificacoes.paraPush(ids).stream()
				.filter(aviso -> aviso.apareceEm().isAfter(agora.minus(ATRASO_MAXIMO)))
				.toList();
		Map<Long, List<InscricaoPush>> aparelhos = inscricoes
				.findByContaIdIn(avisos.stream().map(LinhaParaPush::contaId).distinct().toList()).stream()
				.collect(Collectors.groupingBy(InscricaoPush::getContaId));
		return avisos.stream()
				.flatMap(aviso -> aparelhos.getOrDefault(aviso.contaId(), List.of()).stream()
						.map(aparelho -> new Envio(aparelho, mensagem(aviso.linha()))))
				.toList();
	}

	private void enviar(Envio envio) {
		InscricaoPush aparelho = envio.inscricao();
		try {
			URI endereco = endereco(aparelho.getEndpoint()).filter(regras::permite).orElseThrow();
			Base64.Decoder base64 = Base64.getUrlDecoder();
			byte[] corpo = CriptografiaWebPush.cifrar(base64.decode(aparelho.getP256dh()),
					base64.decode(aparelho.getAuth()), envio.mensagem());
			HttpRequest pedido = HttpRequest.newBuilder(endereco)
					.timeout(Duration.ofSeconds(10))
					.header("Authorization", vapid.orElseThrow().autorizacao(endereco, agora()))
					.header("Content-Encoding", "aes128gcm")
					.header("Content-Type", "application/octet-stream")
					.header("TTL", String.valueOf(GUARDAR_NO_SERVICO.toSeconds()))
					.header("Urgency", "high")
					.POST(HttpRequest.BodyPublishers.ofByteArray(corpo))
					.build();
			HttpResponse<String> resposta = http.send(pedido, HttpResponse.BodyHandlers.ofString());
			int status = resposta.statusCode();
			if (status == 404 || status == 410) {
				// O aparelho cancelou a inscrição por fora (desinstalou, limpou os dados do navegador...).
				inscricoes.apagarExpirada(aparelho.getId());
				log.info("Aparelho sem inscrição removido: {}", aparelho);
			} else if (status >= 300) {
				// O motivo vem no corpo (ex.: {"reason":"BadJwtToken"}); não traz nada do aparelho nem da mensagem.
				String motivo = resposta.body().replaceAll("\\s+", " ");
				log.warn("Serviço de push recusou o aviso: status {}, {}, motivo: {}", status, aparelho,
						motivo.substring(0, Math.min(200, motivo.length())));
			}
		} catch (IOException | RuntimeException e) {
			log.warn("Falha ao enviar push para {}: {}", aparelho, e.toString());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/** O que aparece no aparelho: a mesma frase do sininho, com o valor por extenso, como nos bancos. */
	byte[] mensagem(LinhaDeNotificacao aviso) {
		NotificacaoResponse texto = NotificacaoResponse.de(aviso);
		String corpo = switch (aviso.tipo()) {
		case DINHEIRO_RECEBIDO -> "Você recebeu " + Dinheiro.formatar(texto.valor()) + " de " + aviso.nomeOrigem() + ".";
		case AUMENTO_DE_LIMITE_PEDIDO -> "Novo limite de " + Dinheiro.formatar(texto.valor()) + " a partir de "
				+ aviso.detalhe() + ". Não foi você? Abra o app.";
		case LIMITE_AUMENTADO -> "Seu limite diário agora é de " + Dinheiro.formatar(texto.valor()) + ".";
		case ESTORNO_RECEBIDO -> "Você recebeu de volta " + Dinheiro.formatar(texto.valor())
				+ " da transferência para " + aviso.nomeOrigem() + ".";
		case ESTORNO_DEBITADO -> Dinheiro.formatar(texto.valor()) + " recebidos de " + aviso.nomeDestino()
				+ " foram devolvidos.";
		case CONTA_BLOQUEADA, CONTA_DESBLOQUEADA -> texto.mensagem();
		default -> texto.mensagem() + " Não foi você? Abra o app.";
		};
		Map<String, String> conteudo = new LinkedHashMap<>();
		conteudo.put("titulo", texto.titulo());
		conteudo.put("corpo", corpo);
		conteudo.put("url", aviso.transacaoId() != null ? "/comprovantes/" + aviso.transacaoId() : "/notificacoes");
		conteudo.put("tag", "aviso-" + aviso.id()); // o mesmo aviso nunca aparece duas vezes no aparelho
		return json.writeValueAsString(conteudo).getBytes(StandardCharsets.UTF_8);
	}

	// ---------- auxiliares ----------

	private static Optional<URI> endereco(String texto) {
		try {
			return Optional.of(new URI(texto));
		} catch (URISyntaxException e) {
			return Optional.empty();
		}
	}

	private static void conferirChaves(String p256dh, String auth) {
		try {
			ChavesEc.publica(Base64.getUrlDecoder().decode(p256dh));
			if (Base64.getUrlDecoder().decode(auth).length != 16) {
				throw new IllegalArgumentException();
			}
		} catch (IllegalArgumentException e) {
			throw new RequisicaoInvalidaException("As chaves do aparelho são inválidas.");
		}
	}

	private Long contaAberta(Long usuarioId) {
		var conta = contas.findByUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		if (conta.estaEncerrada()) {
			throw new ContaEncerradaException();
		}
		return conta.getId();
	}

	private Instant agora() {
		return Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
	}

}

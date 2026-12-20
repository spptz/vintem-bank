package br.com.vintembank.push;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.net.URI;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * VAPID (RFC 8292): como o servidor prova ao serviço de push que é ele mesmo. Cada envio leva um JWT curto,
 * assinado com a chave privada do servidor (ES256), e a chave pública ao lado. Os aparelhos se inscreveram
 * com essa mesma pública, então só quem tem a privada consegue mandar avisos para eles.
 */
public final class Vapid {

	/** O máximo que os serviços aceitam é 24 horas. */
	private static final Duration VALIDADE = Duration.ofHours(12);

	private static final Base64.Encoder BASE64URL = Base64.getUrlEncoder().withoutPadding();

	private final ECPrivateKey privada;
	private final String publica;
	private final String contato;

	/**
	 * @param publica em base64url, como o front recebe
	 * @param contato uma URL https ou "mailto:", para o serviço de push saber a quem reclamar
	 */
	public Vapid(String publica, String privada, String contato) {
		Base64.Decoder decodificador = Base64.getUrlDecoder();
		ChavesEc.publica(decodificador.decode(publica)); // só confere se é válida
		this.privada = ChavesEc.privada(decodificador.decode(privada));
		this.publica = publica;
		this.contato = contato;
	}

	/** O valor do cabeçalho Authorization para enviar a este endereço. */
	public String autorizacao(URI endereco, Instant agora) {
		String origem = endereco.getScheme() + "://" + endereco.getRawAuthority();
		String cabecalho = base64("{\"typ\":\"JWT\",\"alg\":\"ES256\"}");
		String dados = base64("{\"aud\":\"%s\",\"exp\":%d,\"sub\":\"%s\"}"
				.formatted(origem, agora.plus(VALIDADE).getEpochSecond(), contato));
		String assinado = cabecalho + "." + dados;
		return "vapid t=" + assinado + "." + BASE64URL.encodeToString(assinar(assinado)) + ", k=" + publica;
	}

	public String publica() {
		return publica;
	}

	private byte[] assinar(String texto) {
		try {
			// "inP1363Format": a assinatura sai como r e s colados, 64 bytes, que é o que o JWT espera.
			Signature assinatura = Signature.getInstance("SHA256withECDSAinP1363Format");
			assinatura.initSign(privada);
			assinatura.update(texto.getBytes(UTF_8));
			return assinatura.sign();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Falha ao assinar o VAPID", e);
		}
	}

	private static String base64(String json) {
		return BASE64URL.encodeToString(json.getBytes(UTF_8));
	}

}

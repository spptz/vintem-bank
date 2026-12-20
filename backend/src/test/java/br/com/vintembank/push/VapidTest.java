package br.com.vintembank.push;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;

import org.junit.jupiter.api.Test;

class VapidTest {

	/** O par do exemplo da RFC 8291, reaproveitado: qualquer par P-256 serve. */
	static final String PUBLICA = "BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8";
	static final String PRIVADA = "yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw";

	@Test
	void assinaUmJwtQueAChavePublicaConfere() throws Exception {
		Vapid vapid = new Vapid(PUBLICA, PRIVADA, "https://vintem.exemplo");

		String cabecalho = vapid.autorizacao(URI.create("https://web.push.apple.com:443/QGu1Z0?x=1"),
				Instant.parse("2026-12-20T12:00:00Z"));

		assertThat(cabecalho).startsWith("vapid t=").endsWith(", k=" + PUBLICA);
		String jwt = cabecalho.substring("vapid t=".length(), cabecalho.indexOf(','));
		String[] partes = jwt.split("\\.");
		assertThat(new String(Base64.getUrlDecoder().decode(partes[1]), UTF_8)).isEqualTo(
				"{\"aud\":\"https://web.push.apple.com:443\",\"exp\":" + Instant.parse("2026-12-21T00:00:00Z").getEpochSecond() + ",\"sub\":\"https://vintem.exemplo\"}");

		Signature verificacao = Signature.getInstance("SHA256withECDSAinP1363Format");
		verificacao.initVerify(ChavesEc.publica(Base64.getUrlDecoder().decode(PUBLICA)));
		verificacao.update((partes[0] + "." + partes[1]).getBytes(UTF_8));
		assertThat(verificacao.verify(Base64.getUrlDecoder().decode(partes[2]))).isTrue();
	}

}

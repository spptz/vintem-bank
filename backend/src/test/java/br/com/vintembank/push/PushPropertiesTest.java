package br.com.vintembank.push;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import br.com.vintembank.config.PushProperties;

/** Para quem o servidor aceita enviar. Um erro aqui deixaria qualquer um usar o servidor para chamar outros. */
class PushPropertiesTest {

	private static final PushProperties PRODUCAO = new PushProperties("x", "y", "https://vintem.exemplo",
			List.of("push.apple.com", "fcm.googleapis.com", "push.services.mozilla.com", "notify.windows.com"), true, "saida:8888");

	@org.junit.jupiter.api.Test
	void leOEnderecoDoProxy() {
		assertThat(PRODUCAO.enderecoDoProxy()).hasValueSatisfying(proxy -> {
			assertThat(proxy.getHostString()).isEqualTo("saida");
			assertThat(proxy.getPort()).isEqualTo(8888);
		});
		assertThat(new PushProperties("x", "y", "z", List.of("a"), true, "").enderecoDoProxy()).isEmpty();
	}

	@ParameterizedTest
	@CsvSource({
			"https://web.push.apple.com/QGu1Z0abc, true",
			"https://fcm.googleapis.com/fcm/send/abc, true",
			"https://updates.push.services.mozilla.com/wpush/v2/abc, true",
			"https://wns2-bl2p.notify.windows.com/w/?token=abc, true",
			"http://web.push.apple.com/abc, false", // sem https
			"https://push.apple.com.exemplo.com/abc, false", // só começa parecido
			"https://evilpush.apple.com.br/abc, false",
			"https://notpush.apple.com/abc, false", // termina igual, mas não é subdomínio
			"https://exemplo.com/push.apple.com, false",
			"https://usuario@web.push.apple.com/abc, false",
			"https://169.254.169.254/latest/meta-data, false",
			"https://localhost:8080/api, false",
			"file:///etc/passwd, false" })
	void soOsServicosConhecidosEComHttps(String endereco, boolean permitido) {
		assertThat(PRODUCAO.permite(URI.create(endereco))).isEqualTo(permitido);
	}

}

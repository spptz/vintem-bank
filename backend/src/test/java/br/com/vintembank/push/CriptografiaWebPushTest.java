package br.com.vintembank.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.util.Base64;

import org.junit.jupiter.api.Test;

/** O exemplo da seção 5 da RFC 8291: com as mesmas entradas, o resultado tem de ser o mesmo, byte a byte. */
class CriptografiaWebPushTest {

	private static final Base64.Decoder B64 = Base64.getUrlDecoder();

	private static final byte[] PUBLICA_DO_APARELHO = B64.decode(
			"BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4");
	private static final byte[] PRIVADA_DO_APARELHO = B64.decode("q1dXpw3UpT5VOmu_cf_v6ih07Aems3njxI-JWgLcM94");
	private static final byte[] PUBLICA_DO_SERVIDOR = B64.decode(
			"BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8");
	private static final byte[] PRIVADA_DO_SERVIDOR = B64.decode("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw");
	private static final byte[] SAL = B64.decode("DGv6ra1nlYgDCS1FRnbzlw");
	private static final byte[] SEGREDO = B64.decode("BTBZMqHH6r4Tts7J_aSIgg");
	private static final byte[] MENSAGEM = "When I grow up, I want to be a watermelon".getBytes(StandardCharsets.US_ASCII);

	@Test
	void chegaAoMesmoResultadoDaRfc() {
		KeyPair servidor = new KeyPair(ChavesEc.publica(PUBLICA_DO_SERVIDOR), ChavesEc.privada(PRIVADA_DO_SERVIDOR));

		byte[] corpo = CriptografiaWebPush.cifrar(PUBLICA_DO_APARELHO, SEGREDO, MENSAGEM, servidor, SAL);

		assertThat(Base64.getUrlEncoder().withoutPadding().encodeToString(corpo)).isEqualTo(
				"DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27ml"
						+ "mlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPT"
						+ "pK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN");
	}

	@Test
	void oAparelhoAbreOQueFoiCifrado() throws Exception {
		byte[] corpo = CriptografiaWebPush.cifrar(PUBLICA_DO_APARELHO, SEGREDO, MENSAGEM);

		assertThat(DecifrarWebPush.decifrar(corpo, ChavesEc.privada(PRIVADA_DO_APARELHO), PUBLICA_DO_APARELHO, SEGREDO))
				.isEqualTo(MENSAGEM);
	}

	@Test
	void cadaEnvioSaiDiferente() {
		assertThat(CriptografiaWebPush.cifrar(PUBLICA_DO_APARELHO, SEGREDO, MENSAGEM))
				.isNotEqualTo(CriptografiaWebPush.cifrar(PUBLICA_DO_APARELHO, SEGREDO, MENSAGEM));
	}

	@Test
	void recusaChaveQueNaoEDaCurva() {
		byte[] torta = PUBLICA_DO_APARELHO.clone();
		torta[64] ^= 1; // um bit a mais: o ponto sai da curva

		assertThatThrownBy(() -> CriptografiaWebPush.cifrar(torta, SEGREDO, MENSAGEM))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> ChavesEc.publica(new byte[10])).isInstanceOf(IllegalArgumentException.class);
	}

}

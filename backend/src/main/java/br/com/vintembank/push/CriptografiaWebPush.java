package br.com.vintembank.push;

import static java.nio.charset.StandardCharsets.US_ASCII;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Cifra uma mensagem para um aparelho, como manda a RFC 8291 (Web Push). Só o aparelho consegue ler: nem a
 * Apple, nem o Google, que entregam a mensagem, sabem o que vai dentro.
 *
 * Em resumo: para cada mensagem, o servidor cria um par de chaves descartável e combina a privada dele com a
 * pública do aparelho (ECDH). O aparelho faz a conta oposta e chega ao mesmo segredo. Desse segredo saem a
 * chave e o nonce do AES-128-GCM, que cifra a mensagem e detecta qualquer alteração no caminho.
 *
 * Tudo com o que já vem no Java; o teste confere o resultado com o exemplo da própria RFC, byte a byte.
 */
public final class CriptografiaWebPush {

	/** O tamanho máximo de um registro. A mensagem inteira vai num registro só. */
	private static final int TAMANHO_DO_REGISTRO = 4096;

	/** O que sobra para a mensagem: o registro menos o delimitador (1 byte) e a etiqueta do GCM (16). */
	static final int MAXIMO_DA_MENSAGEM = TAMANHO_DO_REGISTRO - 17;

	private static final SecureRandom ALEATORIO = new SecureRandom();

	private CriptografiaWebPush() {
	}

	/**
	 * @param publicaDoAparelho a chave "p256dh" da inscrição, 65 bytes
	 * @param segredo           o "auth" da inscrição, 16 bytes
	 * @return o corpo pronto para enviar, com o cabeçalho "aes128gcm" na frente
	 */
	public static byte[] cifrar(byte[] publicaDoAparelho, byte[] segredo, byte[] mensagem) {
		try {
			KeyPairGenerator gerador = KeyPairGenerator.getInstance("EC");
			gerador.initialize(new ECGenParameterSpec("secp256r1"));
			byte[] sal = new byte[16];
			ALEATORIO.nextBytes(sal);
			return cifrar(publicaDoAparelho, segredo, mensagem, gerador.generateKeyPair(), sal);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Falha ao gerar a chave descartável", e);
		}
	}

	/** O mesmo, com a chave descartável e o sal escolhidos por quem chama. Só o teste usa. */
	static byte[] cifrar(byte[] publicaDoAparelho, byte[] segredo, byte[] mensagem, KeyPair descartavel, byte[] sal) {
		if (mensagem.length > MAXIMO_DA_MENSAGEM) {
			throw new IllegalArgumentException("Mensagem grande demais para um push.");
		}
		try {
			byte[] publicaDoServidor = ChavesEc.emBytes((ECPublicKey) descartavel.getPublic());

			KeyAgreement acordo = KeyAgreement.getInstance("ECDH");
			acordo.init(descartavel.getPrivate());
			acordo.doPhase(ChavesEc.publica(publicaDoAparelho), true);
			byte[] segredoEcdh = acordo.generateSecret();

			// HKDF (RFC 5869) feito à mão: cada passo é um HMAC-SHA-256.
			byte[] prkDaChave = hmac(segredo, segredoEcdh);
			byte[] materialDaChave = hmac(prkDaChave,
					juntar(ascii("WebPush: info\0"), publicaDoAparelho, publicaDoServidor, new byte[] { 1 }));
			byte[] prk = hmac(sal, materialDaChave);
			byte[] chaveDoConteudo = Arrays.copyOf(hmac(prk, juntar(ascii("Content-Encoding: aes128gcm\0"), new byte[] { 1 })), 16);
			byte[] nonce = Arrays.copyOf(hmac(prk, juntar(ascii("Content-Encoding: nonce\0"), new byte[] { 1 })), 12);

			Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
			aes.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(chaveDoConteudo, "AES"), new GCMParameterSpec(128, nonce));
			// 0x02 marca o fim do último (e único) registro.
			byte[] cifrado = aes.doFinal(juntar(mensagem, new byte[] { 2 }));

			ByteBuffer cabecalho = ByteBuffer.allocate(16 + 4 + 1 + publicaDoServidor.length)
					.put(sal).putInt(TAMANHO_DO_REGISTRO).put((byte) publicaDoServidor.length).put(publicaDoServidor);
			return juntar(cabecalho.array(), cifrado);
		} catch (GeneralSecurityException e) {
			throw new IllegalArgumentException("Não foi possível cifrar para este aparelho.", e);
		}
	}

	static byte[] hmac(byte[] chave, byte[] dados) throws GeneralSecurityException {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(chave, "HmacSHA256"));
		return mac.doFinal(dados);
	}

	static byte[] ascii(String texto) {
		return texto.getBytes(US_ASCII);
	}

	static byte[] juntar(byte[]... partes) {
		ByteArrayOutputStream saida = new ByteArrayOutputStream();
		for (byte[] parte : partes) {
			saida.writeBytes(parte);
		}
		return saida.toByteArray();
	}

}

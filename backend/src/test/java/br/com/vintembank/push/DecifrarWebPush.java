package br.com.vintembank.push;

import java.nio.ByteBuffer;
import java.security.interfaces.ECPrivateKey;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** O lado do aparelho, só para os testes: abre uma mensagem cifrada pela CriptografiaWebPush. */
public final class DecifrarWebPush {

	private DecifrarWebPush() {
	}

	public static byte[] decifrar(byte[] corpo, ECPrivateKey privadaDoAparelho, byte[] publicaDoAparelho,
			byte[] segredo) throws Exception {
		ByteBuffer leitor = ByteBuffer.wrap(corpo);
		byte[] sal = new byte[16];
		leitor.get(sal);
		leitor.getInt(); // tamanho do registro
		byte[] publicaDoServidor = new byte[leitor.get()];
		leitor.get(publicaDoServidor);
		byte[] cifrado = new byte[leitor.remaining()];
		leitor.get(cifrado);

		KeyAgreement acordo = KeyAgreement.getInstance("ECDH");
		acordo.init(privadaDoAparelho);
		acordo.doPhase(ChavesEc.publica(publicaDoServidor), true);
		byte[] prkDaChave = CriptografiaWebPush.hmac(segredo, acordo.generateSecret());
		byte[] material = CriptografiaWebPush.hmac(prkDaChave, CriptografiaWebPush.juntar(
				CriptografiaWebPush.ascii("WebPush: info\0"), publicaDoAparelho, publicaDoServidor, new byte[] { 1 }));
		byte[] prk = CriptografiaWebPush.hmac(sal, material);
		byte[] chave = Arrays.copyOf(CriptografiaWebPush.hmac(prk, CriptografiaWebPush.juntar(
				CriptografiaWebPush.ascii("Content-Encoding: aes128gcm\0"), new byte[] { 1 })), 16);
		byte[] nonce = Arrays.copyOf(CriptografiaWebPush.hmac(prk, CriptografiaWebPush.juntar(
				CriptografiaWebPush.ascii("Content-Encoding: nonce\0"), new byte[] { 1 })), 12);

		Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
		aes.init(Cipher.DECRYPT_MODE, new SecretKeySpec(chave, "AES"), new GCMParameterSpec(128, nonce));
		byte[] aberto = aes.doFinal(cifrado);
		return Arrays.copyOf(aberto, aberto.length - 1); // tira o delimitador 0x02
	}

}

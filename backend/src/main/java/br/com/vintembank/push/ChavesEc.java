package br.com.vintembank.push;

import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;

/**
 * Converte chaves da curva P-256 entre o formato da Web Push (bytes crus) e o do Java.
 *
 * Uma chave pública é um ponto (x, y) da curva. Na Web Push ela viaja "descomprimida": o byte 0x04 seguido
 * de x e de y, com 32 bytes cada, num total de 65. A chave privada é um número de 32 bytes.
 */
public final class ChavesEc {

	static final ECParameterSpec P256 = parametrosDaCurva();

	private ChavesEc() {
	}

	/** @throws IllegalArgumentException se não for uma chave pública P-256 válida */
	public static ECPublicKey publica(byte[] bytes) {
		if (bytes.length != 65 || bytes[0] != 0x04) {
			throw new IllegalArgumentException("Chave pública com formato inválido.");
		}
		ECPoint ponto = new ECPoint(new BigInteger(1, Arrays.copyOfRange(bytes, 1, 33)),
				new BigInteger(1, Arrays.copyOfRange(bytes, 33, 65)));
		try {
			return (ECPublicKey) KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(ponto, P256));
		} catch (GeneralSecurityException e) {
			throw new IllegalArgumentException("Chave pública fora da curva P-256.", e);
		}
	}

	public static ECPrivateKey privada(byte[] bytes) {
		if (bytes.length != 32) {
			throw new IllegalArgumentException("Chave privada com formato inválido.");
		}
		try {
			return (ECPrivateKey) KeyFactory.getInstance("EC")
					.generatePrivate(new ECPrivateKeySpec(new BigInteger(1, bytes), P256));
		} catch (GeneralSecurityException e) {
			throw new IllegalArgumentException("Chave privada inválida.", e);
		}
	}

	/** 0x04 + x + y. */
	public static byte[] emBytes(ECPublicKey chave) {
		byte[] bytes = new byte[65];
		bytes[0] = 0x04;
		copiar32(chave.getW().getAffineX(), bytes, 1);
		copiar32(chave.getW().getAffineY(), bytes, 33);
		return bytes;
	}

	/** O BigInteger pode ter um byte de sinal a mais, ou bytes a menos: aqui ele vira exatamente 32. */
	private static void copiar32(BigInteger numero, byte[] destino, int inicio) {
		byte[] bytes = numero.toByteArray();
		int sobra = Math.max(0, bytes.length - 32);
		int tamanho = bytes.length - sobra;
		System.arraycopy(bytes, sobra, destino, inicio + 32 - tamanho, tamanho);
	}

	private static ECParameterSpec parametrosDaCurva() {
		try {
			AlgorithmParameters parametros = AlgorithmParameters.getInstance("EC");
			parametros.init(new ECGenParameterSpec("secp256r1"));
			return parametros.getParameterSpec(ECParameterSpec.class);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Curva P-256 indisponível", e);
		}
	}

}

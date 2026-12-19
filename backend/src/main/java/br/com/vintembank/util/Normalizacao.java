package br.com.vintembank.util;

import java.util.Locale;

/** Deixa CPF e e-mail sempre no mesmo formato antes de salvar ou buscar no banco. */
public final class Normalizacao {

	private Normalizacao() {
	}

	/** "529.982.247-25" vira "52998224725". */
	public static String somenteDigitos(String texto) {
		return texto == null ? "" : texto.replaceAll("\\D", "");
	}

	/** " Maria@Exemplo.COM " vira "maria@exemplo.com". */
	public static String email(String email) {
		return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
	}

	/** Tira espaços do começo e do fim, comuns ao colar um texto. Null continua null. */
	public static String semEspacosNasPontas(String texto) {
		return texto == null ? null : texto.strip();
	}

	/**
	 * Deixa o comentário de uma transferência numa linha só, ou null se ele estiver vazio.
	 *
	 * Tira também os caracteres invisíveis de controle. Alguns invertem a direção do texto na tela, e quem
	 * recebe leria uma coisa diferente da que foi escrita.
	 */
	public static String comentario(String texto) {
		if (texto == null) {
			return null;
		}
		String limpo = texto.replaceAll("\\s+", " ")
				.replaceAll("[\\p{Cntrl}\\x{202A}-\\x{202E}\\x{2066}-\\x{2069}]", "")
				.strip();
		return limpo.isEmpty() ? null : limpo;
	}

	/** "52998224725" vira "***.982.247-**". Mostra só o miolo, como nos comprovantes de banco. */
	public static String mascararCpf(String cpf) {
		String digitos = somenteDigitos(cpf);
		if (digitos.length() != 11) {
			return "***.***.***-**";
		}
		return "***." + digitos.substring(3, 6) + "." + digitos.substring(6, 9) + "-**";
	}

}

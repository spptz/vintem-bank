package br.com.vintembank.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Transforma o User-Agent, o texto com que o navegador se apresenta, em algo que uma pessoa reconhece:
 * "Chrome no Windows". É uma pista para o dono da conta, não uma prova: qualquer um pode enviar o texto que
 * quiser. Por isso o original nunca é guardado nem mostrado, e o que não for reconhecido vira null.
 */
public final class Aparelho {

	/** A ordem importa: o Edge também diz "Chrome" e "Safari", e o Chrome também diz "Safari". */
	private static final Map<String, String> NAVEGADORES = emOrdem(
			"Edg", "Edge", "OPR/", "Opera", "SamsungBrowser/", "Samsung Internet", "Firefox/", "Firefox",
			"FxiOS/", "Firefox", "CriOS/", "Chrome", "Chrome/", "Chrome", "Safari/", "Safari");

	/** Aqui também: o Android diz "Linux", e o iPhone diz "like Mac OS X". */
	private static final Map<String, String> SISTEMAS = emOrdem(
			"Android", "no Android", "iPhone", "no iPhone", "iPad", "no iPad", "Windows", "no Windows",
			"Mac OS X", "no Mac", "CrOS", "no Chromebook", "Linux", "no Linux");

	private Aparelho() {
	}

	/** @return por exemplo "Safari no iPhone", ou null se não der para reconhecer */
	public static String descrever(String userAgent) {
		if (userAgent == null) {
			return null;
		}
		String navegador = primeiro(NAVEGADORES, userAgent);
		String sistema = primeiro(SISTEMAS, userAgent);
		if (navegador == null || sistema == null) {
			return null;
		}
		return navegador + " " + sistema;
	}

	private static String primeiro(Map<String, String> opcoes, String userAgent) {
		return opcoes.entrySet().stream()
				.filter(opcao -> userAgent.contains(opcao.getKey()))
				.map(Map.Entry::getValue).findFirst().orElse(null);
	}

	private static Map<String, String> emOrdem(String... pares) {
		Map<String, String> mapa = new LinkedHashMap<>(); // Map.of não mantém a ordem
		for (int i = 0; i < pares.length; i += 2) {
			mapa.put(pares[i], pares[i + 1]);
		}
		return mapa;
	}

}

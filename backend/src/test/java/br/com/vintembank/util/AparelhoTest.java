package br.com.vintembank.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class AparelhoTest {

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			Chrome no Windows | Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Safari/537.36
			Edge no Windows | Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Safari/537.36 Edg/149.0.0.0
			Firefox no Linux | Mozilla/5.0 (X11; Linux x86_64; rv:150.0) Gecko/20100101 Firefox/150.0
			Chrome no Android | Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Mobile Safari/537.36
			Safari no iPhone | Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.5 Mobile/15E148 Safari/604.1
			Chrome no iPhone | Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/149.0.0.0 Mobile/15E148 Safari/604.1
			Safari no Mac | Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.5 Safari/605.1.15""")
	void reconheceOsMaisComuns(String esperado, String userAgent) {
		assertThat(Aparelho.descrever(userAgent)).isEqualTo(esperado);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "curl/8.10.1", "Windows", "<script>alert(1)</script>" })
	void oQueNaoReconheceViraNull(String userAgent) {
		assertThat(Aparelho.descrever(userAgent)).isNull();
	}

	/** Quem manda um texto malicioso junto de um conhecido não consegue fazê-lo aparecer no aviso. */
	@Test
	void nuncaRepeteOTextoRecebido() {
		assertThat(Aparelho.descrever("Chrome/1 Windows <b>Ligue para 0800</b>")).isEqualTo("Chrome no Windows");
	}

}

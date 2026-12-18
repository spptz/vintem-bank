package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NormalizacaoTest {

	@Test
	void tiraAPontuacaoDoCpf() {
		assertThat(Normalizacao.somenteDigitos("529.982.247-25")).isEqualTo("52998224725");
	}

	@Test
	void deixaOEmailEmMinusculasESemEspacos() {
		assertThat(Normalizacao.email("  Maria@Exemplo.COM ")).isEqualTo("maria@exemplo.com");
	}

	@Test
	void mascaraOCpfMostrandoSoOMiolo() {
		assertThat(Normalizacao.mascararCpf("52998224725")).isEqualTo("***.982.247-**");
	}

	@Test
	void mascaraTudoSeOCpfForInvalido() {
		assertThat(Normalizacao.mascararCpf("123")).isEqualTo("***.***.***-**");
	}

}

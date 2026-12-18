package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

/** Teste de unidade puro: não sobe Spring nem banco, roda em milissegundos. */
class GeradorNumeroContaTest {

	@Test
	void calculaODigitoVerificadorPeloModulo11() {
		// 4×7 + 8×6 + 2×5 + 9×4 + 1×3 + 3×2 = 131; 131 % 11 = 10; 11 − 10 = 1
		assertThat(GeradorNumeroConta.calcularDigitoVerificador("482913")).isEqualTo(1);
	}

	@Test
	void quandoOCalculoDa10Ou11ODigitoViraZero() {
		assertThat(GeradorNumeroConta.calcularDigitoVerificador("000000")).isZero(); // 11 − 0 = 11
		assertThat(GeradorNumeroConta.calcularDigitoVerificador("000006")).isZero(); // 11 − (12 % 11) = 10
	}

	@Test
	void geraNoFormatoSeisDigitosTracoDigito() {
		RandomGenerator sempre482913 = new RandomGenerator() {
			@Override
			public long nextLong() {
				return 0;
			}

			@Override
			public int nextInt(int limite) {
				return 482913;
			}
		};

		assertThat(new GeradorNumeroConta(sempre482913).gerar()).isEqualTo("482913-1");
	}

	@Test
	void completaComZerosAEsquerda() {
		RandomGenerator sempre42 = new RandomGenerator() {
			@Override
			public long nextLong() {
				return 0;
			}

			@Override
			public int nextInt(int limite) {
				return 42;
			}
		};

		assertThat(new GeradorNumeroConta(sempre42).gerar()).startsWith("000042-");
	}

	@Test
	void todoNumeroGeradoEhValido() {
		GeradorNumeroConta gerador = new GeradorNumeroConta();
		for (int i = 0; i < 1_000; i++) {
			assertThat(GeradorNumeroConta.ehValido(gerador.gerar())).isTrue();
		}
	}

	@Test
	void recusaNumerosComDigitoErradoOuFormatoInvalido() {
		assertThat(GeradorNumeroConta.ehValido("482913-1")).isTrue();
		assertThat(GeradorNumeroConta.ehValido("482913-2")).isFalse();
		assertThat(GeradorNumeroConta.ehValido("482931-1")).isFalse(); // dois dígitos trocados de lugar
		assertThat(GeradorNumeroConta.ehValido("4829131")).isFalse();
		assertThat(GeradorNumeroConta.ehValido("48291-1")).isFalse();
		assertThat(GeradorNumeroConta.ehValido(null)).isFalse();
	}

}

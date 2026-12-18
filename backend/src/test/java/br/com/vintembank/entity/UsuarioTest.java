package br.com.vintembank.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/** As regras do limite de login moram na entidade, então dá para testá-las sem Spring e sem banco. */
class UsuarioTest {

	private static final Instant AGORA = Instant.parse("2026-12-17T12:00:00Z");
	private static final Duration QUINZE_MINUTOS = Duration.ofMinutes(15);

	private final Usuario usuario = new Usuario("Maria", "52998224725", "maria@exemplo.com", "hash");

	@Test
	void quatroErrosAindaNaoBloqueiam() {
		for (int i = 0; i < 4; i++) {
			assertThat(usuario.registrarFalhaDeLogin(AGORA, 5, QUINZE_MINUTOS)).isFalse();
		}

		assertThat(usuario.loginBloqueado(AGORA)).isFalse();
		assertThat(usuario.getFalhasLogin()).isEqualTo(4);
	}

	@Test
	void oQuintoErroBloqueiaPorQuinzeMinutosEZeraOContador() {
		errar(4);

		assertThat(usuario.registrarFalhaDeLogin(AGORA, 5, QUINZE_MINUTOS)).isTrue();
		assertThat(usuario.getBloqueadoAte()).isEqualTo(AGORA.plus(QUINZE_MINUTOS));
		assertThat(usuario.getFalhasLogin()).isZero();
	}

	@Test
	void oBloqueioValeAteOPrazoEDepoisAcaba() {
		errar(5);

		assertThat(usuario.loginBloqueado(AGORA.plus(Duration.ofMinutes(14)))).isTrue();
		assertThat(usuario.loginBloqueado(AGORA.plus(QUINZE_MINUTOS))).isFalse();
	}

	@Test
	void loginCertoZeraOContadorEOBloqueio() {
		errar(4);

		usuario.registrarLoginComSucesso();

		assertThat(usuario.getFalhasLogin()).isZero();
		assertThat(usuario.getBloqueadoAte()).isNull();
	}

	private void errar(int vezes) {
		for (int i = 0; i < vezes; i++) {
			usuario.registrarFalhaDeLogin(AGORA, 5, QUINZE_MINUTOS);
		}
	}

}

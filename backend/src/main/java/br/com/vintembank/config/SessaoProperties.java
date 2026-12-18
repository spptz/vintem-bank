package br.com.vintembank.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Regras da sessão (refresh token), lidas de "vintem.sessao.*" no application.yml. */
@Validated
@ConfigurationProperties(prefix = "vintem.sessao")
public record SessaoProperties(

		/** Sem usar o app por este tempo, a sessão termina. Cada renovação recomeça a contagem. */
		@NotNull
		Duration inatividade,

		/** Tempo máximo de uma sessão, mesmo com uso contínuo. Depois disso, só com a senha. */
		@NotNull
		Duration duracaoMaxima,

		/**
		 * Tolerância para duas abas renovando ao mesmo tempo. Um token reusado dentro desta janela
		 * dá "tente de novo"; depois dela, é tratado como roubo e a sessão inteira cai.
		 */
		@NotNull
		Duration janelaDeReuso,

		/** Caminho do cookie: o navegador só o envia para as rotas de sessão (/api/auth/...). */
		@NotBlank
		String cookieCaminho,

		/** Secure: o cookie só viaja por HTTPS (o navegador abre exceção para localhost). */
		boolean cookieSeguro) {
}

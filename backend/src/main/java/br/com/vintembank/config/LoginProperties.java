package br.com.vintembank.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Limite de tentativas de login, lido de "vintem.login.*" no application.yml. */
@Validated
@ConfigurationProperties(prefix = "vintem.login")
public record LoginProperties(

		/** Quantas senhas erradas seguidas bloqueiam o login. */
		@Min(1)
		int tentativasMaximas,

		/** Por quanto tempo o login fica bloqueado. */
		@NotNull
		Duration tempoDeBloqueio) {
}

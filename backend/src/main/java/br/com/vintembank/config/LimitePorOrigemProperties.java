package br.com.vintembank.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Limites por endereço de internet (IP), lidos de "vintem.limite-por-origem.*" no application.yml. */
@Validated
@ConfigurationProperties(prefix = "vintem.limite-por-origem")
public record LimitePorOrigemProperties(

		/** Logins e cadastros que deram errado. */
		@NotNull @Valid
		Limite falhas,

		/** Contas criadas. */
		@NotNull @Valid
		Limite cadastros) {

	public record Limite(@Min(1) int maximo, @NotNull Duration periodo) {
	}

}

package br.com.vintembank.config;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Regras do limite diário, lidas de "vintem.limite-diario.*" no application.yml. */
@Validated
@ConfigurationProperties(prefix = "vintem.limite-diario")
public record LimiteDiarioProperties(

		/** O maior limite que a pessoa pode pedir. */
		@NotNull
		@DecimalMin("0.01")
		BigDecimal maximo,

		/** Quanto tempo um aumento demora para valer. */
		@NotNull
		Duration esperaParaAumentar) {
}

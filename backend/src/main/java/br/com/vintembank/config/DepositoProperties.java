package br.com.vintembank.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Regras do depósito simulado, lidas de "vintem.deposito.*" no application.yml. */
@Validated
@ConfigurationProperties(prefix = "vintem.deposito")
public record DepositoProperties(

		/** Maior valor aceito num único depósito. */
		@NotNull
		@DecimalMin("0.01")
		BigDecimal valorMaximo) {
}

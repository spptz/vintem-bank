package br.com.vintembank.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Quantas buscas de destinatário sem resultado cada pessoa pode fazer ("vintem.limite-de-consultas.*"). */
@Validated
@ConfigurationProperties(prefix = "vintem.limite-de-consultas")
public record LimiteDeConsultasProperties(@Min(1) int maximo, @NotNull Duration periodo) {
}

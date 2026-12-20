package br.com.vintembank.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

/** Por quanto tempo os avisos ficam guardados ("vintem.notificacoes.*"). */
@Validated
@ConfigurationProperties(prefix = "vintem.notificacoes")
public record NotificacoesProperties(@NotNull Duration guardarPor) {
}

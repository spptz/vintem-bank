package br.com.vintembank.config;

import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

/**
 * Configurações gerais, lidas de "vintem.*" no application.yml.
 *
 * O fuso horário é o de quem usa o banco: "dia 18" no extrato e "20h" no limite noturno
 * são contados em Brasília, mesmo que o servidor e o banco de dados trabalhem em UTC.
 */
@Validated
@ConfigurationProperties(prefix = "vintem")
public record VintemProperties(

		@NotNull
		ZoneId fusoHorario) {
}

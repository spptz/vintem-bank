package br.com.vintembank.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Configurações do JWT, lidas de "vintem.jwt.*" no application.yml.
 * Se o segredo estiver faltando ou for curto demais, a API nem sobe, com uma mensagem explicando.
 */
@Validated
@ConfigurationProperties(prefix = "vintem.jwt")
public record JwtProperties(

		@NotBlank(message = "defina a variável de ambiente JWT_SECRET (veja o .env.example)")
		@Size(min = 32, message = "JWT_SECRET precisa ter pelo menos 32 caracteres")
		String segredo,

		@NotNull
		Duration expiracao,

		@NotBlank
		String emissor) {

	@Override
	public String toString() {
		return "JwtProperties[expiracao=" + expiracao + ", emissor=" + emissor + "]";
	}

}

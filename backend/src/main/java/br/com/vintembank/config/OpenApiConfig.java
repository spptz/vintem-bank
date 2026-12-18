package br.com.vintembank.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * Documentação em /swagger-ui.html. O botão "Authorize" recebe o token do login,
 * e as rotas protegidas passam a enviar o cabeçalho Authorization sozinhas.
 */
@Configuration
@OpenAPIDefinition(
		info = @Info(
				title = "Vintém Bank API",
				version = "v1",
				description = "Banco digital fictício, feito para estudo. Não movimenta dinheiro real."),
		security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT))
@SecurityScheme(
		name = OpenApiConfig.ESQUEMA_JWT,
		type = SecuritySchemeType.HTTP,
		scheme = "bearer",
		bearerFormat = "JWT")
public class OpenApiConfig {

	static final String ESQUEMA_JWT = "bearerAuth";

}

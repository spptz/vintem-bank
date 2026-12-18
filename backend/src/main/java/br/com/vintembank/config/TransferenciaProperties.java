package br.com.vintembank.config;

import java.math.BigDecimal;
import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import br.com.vintembank.service.JanelaNoturna;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Regras da transferência, lidas de "vintem.transferencia.*" no application.yml. */
@Validated
@ConfigurationProperties(prefix = "vintem.transferencia")
public record TransferenciaProperties(

		/** Soma máxima de transferências enviadas durante uma mesma noite. */
		@NotNull
		@DecimalMin("0.01")
		BigDecimal limiteNoturno,

		/** Hora em que a noite começa (0 a 23). */
		@Min(0)
		@Max(23)
		int horaDeInicioDaNoite,

		/** Hora em que a noite termina (0 a 23). */
		@Min(0)
		@Max(23)
		int horaDeFimDaNoite) {

	/** As horas acima são contadas no fuso geral da aplicação (vintem.fuso-horario). */
	public JanelaNoturna janelaNoturna(ZoneId fusoHorario) {
		return new JanelaNoturna(horaDeInicioDaNoite, horaDeFimDaNoite, fusoHorario);
	}

}

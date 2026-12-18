package br.com.vintembank.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * O "relógio" da aplicação. As regras que dependem de hora (como o limite noturno) pedem a hora
 * a este bean em vez de chamar Instant.now() direto. Nos testes, ele é trocado por um relógio
 * que pode ser ajustado ("agora são 23h"), e dá para testar a regra a qualquer hora do dia.
 */
@Configuration
public class RelogioConfig {

	@Bean
	Clock relogio() {
		return Clock.systemUTC();
	}

}

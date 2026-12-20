package br.com.vintembank.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga os métodos @Scheduled. Hoje só há um: a limpeza diária dos avisos antigos. */
@Configuration
@EnableScheduling
public class AgendamentoConfig {
}

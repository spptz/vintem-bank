package br.com.vintembank.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga os métodos @Scheduled (a limpeza diária dos avisos e a rodada do push) e os @Async (o envio do push,
 * numa outra thread, para quem fez a operação não esperar por ele).
 */
@Configuration
@EnableScheduling
@EnableAsync
public class AgendamentoConfig {
}

package br.com.vintembank;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * O que os testes de integração recebem no lugar do "mundo real":
 * um MySQL descartável no Docker e um relógio que pode ser ajustado.
 */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	MySQLContainer mysqlContainer() {
		return new MySQLContainer(DockerImageName.parse("mysql:8.4"));
	}

	/** @Primary: quando a aplicação pede um Clock, recebe este em vez do relógio de verdade. */
	@Bean
	@Primary
	RelogioDeTeste relogioDeTeste() {
		return new RelogioDeTeste();
	}

}

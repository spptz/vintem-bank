package br.com.vintembank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
// Registra sozinho todas as classes @ConfigurationProperties (JwtProperties, LoginProperties...).
@ConfigurationPropertiesScan
public class VintemBankApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(VintemBankApiApplication.class, args);
	}

}

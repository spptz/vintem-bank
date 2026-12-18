package br.com.vintembank;

import org.springframework.boot.SpringApplication;

public class TestVintemBankApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(VintemBankApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

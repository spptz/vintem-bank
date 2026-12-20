package br.com.vintembank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelarPushRequest(@NotBlank(message = "Informe o endpoint.") @Size(max = 1000) String endpoint) {

	@Override
	public String toString() {
		return "CancelarPushRequest[***]";
	}

}

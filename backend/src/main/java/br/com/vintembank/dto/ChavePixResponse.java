package br.com.vintembank.dto;

import java.time.Instant;

import br.com.vintembank.entity.ChavePix;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;

public record ChavePixResponse(
		Long id,
		TipoChavePix tipo,
		@Schema(description = "Telefone só com dígitos; CPF mascarado, como em toda a API", example = "maria@exemplo.com")
		String valor,
		Instant criadaEm) {

	public static ChavePixResponse de(ChavePix chave) {
		String valor = chave.getTipo() == TipoChavePix.CPF
				? Normalizacao.mascararCpf(chave.getValor())
				: chave.getValor();
		return new ChavePixResponse(chave.getId(), chave.getTipo(), valor, chave.getCriadaEm());
	}

	@Override
	public String toString() {
		return "ChavePixResponse[id=" + id + ", tipo=" + tipo + "]";
	}

}

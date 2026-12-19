package br.com.vintembank.dto;

import br.com.vintembank.entity.TipoChavePix;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Só o tipo: o valor vem do cadastro de quem está logado (ou é sorteado, na aleatória). */
public record CadastrarChavePixRequest(
		@Schema(example = "EMAIL")
		@NotNull(message = "Informe o tipo da chave.")
		TipoChavePix tipo) {
}

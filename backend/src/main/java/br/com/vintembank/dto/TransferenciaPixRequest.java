package br.com.vintembank.dto;

import java.math.BigDecimal;

import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.util.Normalizacao;
import br.com.vintembank.validacao.NumeroDeConta;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransferenciaPixRequest(

		@Schema(example = "EMAIL")
		@NotNull(message = "Informe o tipo da chave.")
		TipoChavePix tipo,

		@Schema(example = "maria@exemplo.com")
		@NotBlank(message = "Informe a chave.")
		@Size(max = 254, message = "Chave longa demais.")
		String chave,

		@Schema(description = "A conta mostrada na consulta da chave, que a pessoa conferiu antes de confirmar",
				example = "482913-1")
		@NotBlank(message = "Informe a conta confirmada.")
		@NumeroDeConta
		String contaConfirmada,

		@Schema(description = "Em reais, com até 2 casas decimais", example = "250.00")
		@NotNull(message = "Informe o valor.")
		@DecimalMin(value = "0.01", message = "O valor precisa ser maior que zero.")
		@Digits(integer = 17, fraction = 2, message = "Use no máximo 2 casas decimais.")
		BigDecimal valor,

		@Schema(description = "Opcional. Quem recebe também vê, e não dá para editar depois", example = "Pizza de sexta")
		@Size(max = 140, message = "O comentário pode ter no máximo 140 caracteres.")
		String comentario,

		@Schema(description = "Opcional, e só quem envia vê. Sem ela, conta como OUTROS. Dá para trocar depois",
				example = "LAZER")
		Categoria categoria) {

	public TransferenciaPixRequest {
		comentario = Normalizacao.umaLinha(comentario);
	}

	@Override
	public String toString() {
		return "TransferenciaPixRequest[tipo=" + tipo + "]";
	}

}

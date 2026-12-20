package br.com.vintembank.dto;

import java.math.BigDecimal;

import br.com.vintembank.entity.Categoria;
import br.com.vintembank.util.Normalizacao;
import br.com.vintembank.validacao.NumeroDeConta;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Não existe campo "conta de origem": ela é sempre a do usuário logado, descoberta pelo token.
 * Se existisse, bastaria trocar o número no JSON para transferir o dinheiro de outra pessoa.
 */
public record TransferenciaRequest(

		@Schema(description = "Número da conta que vai receber", example = "482913-1")
		@NotBlank(message = "Informe a conta de destino.")
		@NumeroDeConta
		String contaDestino,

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

	public TransferenciaRequest {
		contaDestino = contaDestino == null ? null : contaDestino.strip();
		comentario = Normalizacao.umaLinha(comentario);
	}

	// O comentário é um recado particular: não aparece em log.
	@Override
	public String toString() {
		return "TransferenciaRequest[***]";
	}

}

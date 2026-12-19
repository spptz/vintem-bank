package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.entity.Transacao;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * O comprovante de uma transferência, com os mesmos dados de um comprovante de banco.
 * Não mostra o saldo de ninguém: comprovantes são feitos para mostrar ou enviar a outra pessoa.
 */
public record ComprovanteTransferenciaResponse(
		@Schema(description = "Identificador da transação") Long transacaoId,
		@Schema(example = "TRANSFERENCIA") TipoTransacao tipo,
		@Schema(example = "250.00") BigDecimal valor,
		@Schema(description = "Data e hora da operação (UTC)") Instant dataHora,
		@Schema(description = "true se o destino foi encontrado por uma chave Pix") boolean viaPix,
		@Schema(description = "Recado de quem enviou; nulo se não houver", example = "Pizza de sexta") String comentario,
		@Schema(description = "Quem enviou") TitularResponse origem,
		@Schema(description = "Quem recebeu") TitularResponse destino) implements Comprovante {

	public static ComprovanteTransferenciaResponse de(Transacao transacao) {
		return new ComprovanteTransferenciaResponse(
				transacao.getId(),
				transacao.getTipo(),
				transacao.getValor(),
				transacao.getDataHora(),
				transacao.isViaPix(),
				transacao.getComentario(),
				TitularResponse.de(transacao.getContaOrigem()),
				TitularResponse.de(transacao.getContaDestino()));
	}

}

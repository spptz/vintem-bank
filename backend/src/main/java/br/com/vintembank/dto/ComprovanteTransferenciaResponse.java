package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.Categoria;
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
		@Schema(description = "Só para quem enviou; nula para quem recebeu") Categoria categoria,
		@Schema(description = "Quem enviou") TitularResponse origem,
		@Schema(description = "Quem recebeu") TitularResponse destino,
		@Schema(description = "No estorno, a transferência que ele devolveu; nulo nos outros") Long estornoDe,
		@Schema(description = "Se esta transferência foi estornada, o estorno; nulo se não foi") Estorno estorno)
		implements Comprovante {

	public record Estorno(Long transacaoId, @Schema(description = "Quando (UTC)") Instant dataHora) {
	}

	/** @param categoria a de quem enviou, ou null se quem está vendo é quem recebeu */
	public static ComprovanteTransferenciaResponse de(Transacao transacao, Categoria categoria) {
		return de(transacao, categoria, null);
	}

	/** @param estorno o estorno desta transferência, ou null se ela não foi estornada */
	public static ComprovanteTransferenciaResponse de(Transacao transacao, Categoria categoria, Transacao estorno) {
		return new ComprovanteTransferenciaResponse(
				transacao.getId(),
				transacao.getTipo(),
				transacao.getValor(),
				transacao.getDataHora(),
				transacao.isViaPix(),
				transacao.getComentario(),
				categoria,
				TitularResponse.de(transacao.getContaOrigem()),
				TitularResponse.de(transacao.getContaDestino()),
				transacao.getEstornoDe() == null ? null : transacao.getEstornoDe().getId(),
				estorno == null ? null : new Estorno(estorno.getId(), estorno.getDataHora()));
	}

}

package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import br.com.vintembank.entity.TipoTransacao;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Um comprovante: ou de depósito, ou de transferência. O campo "tipo" diz qual dos dois é.
 *
 * "sealed ... permits": só estes dois records podem implementar a interface. O compilador sabe
 * que não existe um terceiro tipo de comprovante.
 *
 * As anotações do Jackson dizem como transformar em JSON: o "tipo" que já existe nos records
 * (EXISTING_PROPERTY) é o que diferencia um formato do outro. As do Swagger documentam isso como
 * "oneOf": a resposta é um dos dois esquemas, escolhido pelo campo "tipo".
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "tipo",
		visible = true)
@JsonSubTypes({
		@JsonSubTypes.Type(value = ComprovanteDepositoResponse.class, name = "DEPOSITO"),
		@JsonSubTypes.Type(value = ComprovanteTransferenciaResponse.class, names = { "TRANSFERENCIA", "ESTORNO" }) })
@Schema(
		oneOf = { ComprovanteDepositoResponse.class, ComprovanteTransferenciaResponse.class },
		discriminatorProperty = "tipo",
		discriminatorMapping = {
				@DiscriminatorMapping(value = "DEPOSITO", schema = ComprovanteDepositoResponse.class),
				@DiscriminatorMapping(value = "TRANSFERENCIA", schema = ComprovanteTransferenciaResponse.class),
				@DiscriminatorMapping(value = "ESTORNO", schema = ComprovanteTransferenciaResponse.class) })
public sealed interface Comprovante permits ComprovanteDepositoResponse, ComprovanteTransferenciaResponse {

	Long transacaoId();

	TipoTransacao tipo();

	BigDecimal valor();

	Instant dataHora();

}

package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.entity.Transacao;
import io.swagger.v3.oas.annotations.media.Schema;

public record ComprovanteDepositoResponse(
		Long transacaoId,
		@Schema(example = "DEPOSITO") TipoTransacao tipo,
		@Schema(example = "150.00") BigDecimal valor,
		@Schema(description = "Número da conta que recebeu", example = "482913-1") String conta,
		@Schema(description = "Saldo logo depois do depósito", example = "150.00") BigDecimal saldoApos,
		@Schema(description = "Data e hora da operação (UTC)") Instant dataHora) implements Comprovante {

	public static ComprovanteDepositoResponse de(Transacao transacao, Lancamento lancamento) {
		return new ComprovanteDepositoResponse(
				transacao.getId(),
				transacao.getTipo(),
				transacao.getValor(),
				lancamento.getConta().getNumero(),
				lancamento.getSaldoApos(),
				transacao.getDataHora());
	}

}

package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.Conta;
import br.com.vintembank.service.LimiteDeTransferencia.Situacao;
import io.swagger.v3.oas.annotations.media.Schema;

public record LimitesResponse(
		@Schema(description = "O limite da conta, das 6h às 20h", example = "20000.00") BigDecimal limiteDiario,
		@Schema(description = "O maior limite que dá para pedir", example = "100000.00") BigDecimal limiteMaximo,
		@Schema(description = "DIA (6h às 20h) ou NOITE (20h às 6h), no horário de Brasília") Periodo periodo,
		@Schema(description = "O limite que vale neste momento; à noite, pode ser menor", example = "20000.00")
		BigDecimal limiteAgora,
		@Schema(description = "Quanto já saiu neste período", example = "1500.00") BigDecimal usado,
		@Schema(description = "Quanto ainda dá para transferir neste período", example = "18500.00")
		BigDecimal disponivel,
		@Schema(description = "Aumento pedido que ainda não vale; nulo se não houver") Aumento aumento) {

	public enum Periodo {
		DIA, NOITE
	}

	public record Aumento(
			@Schema(example = "30000.00") BigDecimal valor,
			@Schema(description = "Quando passa a valer (UTC)") Instant valeEm) {
	}

	public static LimitesResponse de(Conta conta, Situacao situacao, BigDecimal maximo, Instant agora) {
		Aumento aumento = conta.aumentoPendenteEm(agora)
				.map(valeEm -> new Aumento(conta.getLimiteSolicitado(), valeEm)).orElse(null);
		return new LimitesResponse(conta.limiteDiarioEm(agora), maximo,
				situacao.noite() ? Periodo.NOITE : Periodo.DIA, situacao.limite(), situacao.usado(),
				situacao.disponivel(), aumento);
	}

}

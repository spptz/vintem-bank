package br.com.vintembank.dto;

import java.time.Instant;

import br.com.vintembank.entity.TipoAcaoAdmin;
import io.swagger.v3.oas.annotations.media.Schema;

public record AcaoAdminResponse(
		Long id,
		TipoAcaoAdmin tipo,
		@Schema(description = "O administrador que fez") String admin,
		@Schema(example = "482913-1") String conta,
		@Schema(description = "O titular da conta") String titular,
		@Schema(description = "A transação envolvida; nula se não houver") Long transacaoId,
		@Schema(description = "Obrigatório em bloqueio, desbloqueio e estorno") String motivo,
		@Schema(description = "Quando (UTC)") Instant dataHora) {
}

package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.StatusConta;
import br.com.vintembank.util.Instituicao;
import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;

/** Uma conta como o administrador a vê. O CPF continua mascarado: para o trabalho dele, basta. */
public record AdminContaResponse(
		@Schema(example = "0001") String agencia,
		@Schema(example = "482913-1") String numero,
		@Schema(example = "Maria da Silva") String nome,
		@Schema(example = "maria@exemplo.com") String email,
		@Schema(example = "***.982.247-**") String cpfMascarado,
		StatusConta status,
		@Schema(example = "1500.00") BigDecimal saldo,
		@Schema(description = "Quando a conta foi aberta (UTC)") Instant clienteDesde,
		boolean admin) {

	/** Usado direto pela consulta de busca (ContaRepository.buscarParaAdmin). */
	public AdminContaResponse(String numero, String nome, String email, String cpf, StatusConta status,
			BigDecimal saldo, Instant clienteDesde, br.com.vintembank.entity.Papel papel) {
		this(Instituicao.AGENCIA, numero, nome, email, Normalizacao.mascararCpf(cpf), status, saldo, clienteDesde,
				papel == br.com.vintembank.entity.Papel.ADMIN);
	}

}

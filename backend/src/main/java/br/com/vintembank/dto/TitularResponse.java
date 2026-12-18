package br.com.vintembank.dto;

import br.com.vintembank.entity.Conta;
import br.com.vintembank.util.Instituicao;
import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Quem é o dono de uma conta, como aparece na tela "para quem você está enviando" e no comprovante:
 * nome, CPF mascarado, instituição, agência e conta. Nunca o CPF inteiro, o e-mail ou o saldo.
 */
public record TitularResponse(
		@Schema(example = "Maria da Silva") String nome,
		@Schema(example = "***.982.247-**") String cpfMascarado,
		@Schema(example = "Vintém Bank") String instituicao,
		@Schema(example = "0001") String agencia,
		@Schema(example = "482913-1") String conta) {

	/** A conta precisa ter o usuário carregado (dentro de uma transação ou com join fetch). */
	public static TitularResponse de(Conta conta) {
		return new TitularResponse(
				conta.getUsuario().getNome(),
				Normalizacao.mascararCpf(conta.getUsuario().getCpf()),
				Instituicao.NOME,
				Instituicao.AGENCIA,
				conta.getNumero());
	}

}

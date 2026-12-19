package br.com.vintembank.dto;

import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Endereco;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.util.Instituicao;
import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;

/** Os dados cadastrais do usuário logado. O CPF sai sempre mascarado, até para o próprio dono. */
public record PerfilResponse(
		@Schema(example = "Maria da Silva") String nome,
		@Schema(example = "***.982.247-**") String cpfMascarado,
		@Schema(example = "maria@exemplo.com") String email,
		@Schema(description = "DDD e número, somente dígitos; nulo se não cadastrado", example = "31999990000")
		String telefone,
		@Schema(description = "Nulo se não cadastrado") EnderecoResponse endereco,
		@Schema(example = "0001") String agencia,
		@Schema(example = "482913-1") String conta) {

	/** @param endereco pode ser null */
	public static PerfilResponse de(Usuario usuario, Conta conta, Endereco endereco) {
		return new PerfilResponse(
				usuario.getNome(),
				Normalizacao.mascararCpf(usuario.getCpf()),
				usuario.getEmail(),
				usuario.getTelefone(),
				endereco == null ? null : EnderecoResponse.de(endereco),
				Instituicao.AGENCIA,
				conta.getNumero());
	}

	@Override
	public String toString() {
		return "PerfilResponse[***]";
	}

}

package br.com.vintembank.dto;

import br.com.vintembank.entity.Usuario;
import br.com.vintembank.service.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;

public record UsuarioResponse(
		Long id,
		String nome,
		String email,
		@Schema(example = "***.982.247-**") String cpfMascarado) {

	public static UsuarioResponse de(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				Normalizacao.mascararCpf(usuario.getCpf()));
	}

}

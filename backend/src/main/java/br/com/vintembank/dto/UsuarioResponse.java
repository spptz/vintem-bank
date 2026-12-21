package br.com.vintembank.dto;

import java.time.Instant;

import br.com.vintembank.entity.Usuario;
import br.com.vintembank.util.Normalizacao;
import io.swagger.v3.oas.annotations.media.Schema;

public record UsuarioResponse(
		Long id,
		String nome,
		String email,
		@Schema(example = "***.982.247-**") String cpfMascarado,
		@Schema(description = "Quando a foto de perfil foi salva (UTC); nulo se não há foto") Instant fotoAtualizadaEm,
		@Schema(description = "Pode usar o painel de administração") boolean admin) {

	public static UsuarioResponse de(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				Normalizacao.mascararCpf(usuario.getCpf()),
				usuario.getFotoAtualizadaEm(),
				usuario.ehAdmin());
	}

}

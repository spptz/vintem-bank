package br.com.vintembank.service;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import br.com.vintembank.config.JwtProperties;

/**
 * Gera o token JWT do usuário.
 * O conteúdo de um JWT é só codificado em Base64, não criptografado: qualquer um consegue ler.
 * Por isso o token leva apenas o id do usuário, nunca e-mail ou CPF.
 * A assinatura (HS256) garante que ninguém altere o conteúdo sem a chave secreta.
 */
@Service
public class TokenService {

	private final JwtEncoder encoder;
	private final JwtProperties propriedades;

	public TokenService(JwtEncoder encoder, JwtProperties propriedades) {
		this.encoder = encoder;
		this.propriedades = propriedades;
	}

	public TokenGerado gerar(Long usuarioId) {
		Instant agora = Instant.now();
		Instant expiraEm = agora.plus(propriedades.expiracao());

		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(propriedades.emissor())
				.subject(usuarioId.toString())
				.issuedAt(agora)
				.expiresAt(expiraEm)
				.build();
		JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();

		String valor = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
		return new TokenGerado(valor, expiraEm);
	}

	public record TokenGerado(String valor, Instant expiraEm) {

		@Override
		public String toString() {
			return "TokenGerado[expiraEm=" + expiraEm + "]";
		}

	}

}

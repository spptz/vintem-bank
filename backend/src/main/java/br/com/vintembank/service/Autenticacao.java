package br.com.vintembank.service;

import br.com.vintembank.dto.AuthResponse;
import br.com.vintembank.service.SessaoService.NovoRefreshToken;

/**
 * O resultado de um login, cadastro ou renovação: o corpo da resposta (token de acesso e dados)
 * e o refresh token, que o controller coloca num cookie e nunca no corpo.
 */
public record Autenticacao(AuthResponse resposta, NovoRefreshToken refreshToken) {
}

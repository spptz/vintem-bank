package br.com.vintembank.repository;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.TipoNotificacao;

/**
 * Um aviso como sai do banco, já com os dados da transação, numa consulta só.
 * Os campos da transação são nulos nos avisos de segurança. No estorno, a origem é quem devolveu.
 */
public record LinhaDeNotificacao(
		Long id,
		TipoNotificacao tipo,
		BigDecimal valor,
		String detalhe,
		Instant apareceEm,
		Instant lidaEm,
		Long transacaoId,
		BigDecimal valorRecebido,
		Boolean viaPix,
		String nomeOrigem,
		String nomeDestino) {
}

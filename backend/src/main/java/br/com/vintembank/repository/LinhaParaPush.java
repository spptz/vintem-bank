package br.com.vintembank.repository;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.TipoNotificacao;

/** Um aviso a enviar aos aparelhos: o mesmo de LinhaDeNotificacao, mais a conta de quem recebe. */
public record LinhaParaPush(Long contaId, Long id, TipoNotificacao tipo, BigDecimal valor, String detalhe,
		Instant apareceEm, Long transacaoId, BigDecimal valorRecebido, Boolean viaPix, String nomeOrigem, String nomeDestino) {

	public LinhaDeNotificacao linha() {
		return new LinhaDeNotificacao(id, tipo, valor, detalhe, apareceEm, null, transacaoId, valorRecebido, viaPix,
				nomeOrigem, nomeDestino);
	}

}

package br.com.vintembank.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;

import br.com.vintembank.TesteDeIntegracao;

/** Sem @Transactional de propósito, e por isso fora de NotificacaoTest. Não grava nada. */
@TesteDeIntegracao
class NotificacaoForaDeTransacaoTest {

	@Autowired
	private NotificacaoService notificacoes;

	/** Um aviso fora de uma transação não teria como ser desfeito junto com a operação que o causou. */
	@Test
	void naoDaParaAvisarForaDeUmaTransacao() {
		assertThatThrownBy(() -> notificacoes.senhaAlterada(null)).isInstanceOf(IllegalTransactionStateException.class);
	}

}

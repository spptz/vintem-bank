package br.com.vintembank.entity;

public enum TipoNotificacao {

	DINHEIRO_RECEBIDO,
	NOVO_LOGIN,
	SENHA_ALTERADA,
	EMAIL_ALTERADO,
	AUMENTO_DE_LIMITE_PEDIDO,
	LIMITE_AUMENTADO,
	CHAVE_PIX_CADASTRADA,
	CHAVE_PIX_EXCLUIDA,
	/** Para quem tinha enviado: o dinheiro voltou. */
	ESTORNO_RECEBIDO,
	/** Para quem tinha recebido: o dinheiro saiu de volta. */
	ESTORNO_DEBITADO,
	CONTA_BLOQUEADA,
	CONTA_DESBLOQUEADA;

	/** Os de dinheiro, que trazem a transação e o valor dela. Os demais são sobre a segurança da conta. */
	public boolean ehDeDinheiro() {
		return this == DINHEIRO_RECEBIDO || this == ESTORNO_RECEBIDO || this == ESTORNO_DEBITADO;
	}

	public boolean ehDeSeguranca() {
		return !ehDeDinheiro();
	}

}

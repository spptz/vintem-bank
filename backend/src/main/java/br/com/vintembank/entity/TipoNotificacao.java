package br.com.vintembank.entity;

public enum TipoNotificacao {

	DINHEIRO_RECEBIDO,
	NOVO_LOGIN,
	SENHA_ALTERADA,
	EMAIL_ALTERADO,
	AUMENTO_DE_LIMITE_PEDIDO,
	LIMITE_AUMENTADO,
	CHAVE_PIX_CADASTRADA,
	CHAVE_PIX_EXCLUIDA;

	/** Nestes, a tela oferece o atalho "Não foi você?". */
	public boolean ehDeSeguranca() {
		return this != DINHEIRO_RECEBIDO;
	}

}

package br.com.vintembank.entity;

public enum TipoTransacao {
	DEPOSITO,
	TRANSFERENCIA,
	/** Devolve uma transferência, no sentido contrário. Só um administrador faz. */
	ESTORNO
}

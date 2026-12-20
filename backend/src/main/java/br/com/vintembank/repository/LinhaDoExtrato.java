package br.com.vintembank.repository;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.TipoLancamento;
import br.com.vintembank.entity.TipoTransacao;

/**
 * Uma linha do extrato, como sai do banco: o lançamento, a transação dele e as duas pontas
 * (origem e destino), tudo numa consulta só.
 *
 * É uma "projeção": em vez de carregar entidades inteiras (e depois o Hibernate buscar cada
 * relacionamento com uma consulta extra), a consulta monta este record direto com as colunas necessárias.
 *
 * nomeOrigem e contaOrigem são nulos em depósitos (depósito não tem origem).
 * categoria é nula se a pessoa não escolheu nenhuma, e sempre no que entrou.
 */
public record LinhaDoExtrato(
		Long lancamentoId,
		Long transacaoId,
		Instant dataHora,
		TipoLancamento tipo,
		TipoTransacao tipoTransacao,
		BigDecimal valor,
		BigDecimal saldoApos,
		String nomeOrigem,
		String contaOrigem,
		String nomeDestino,
		String contaDestino,
		boolean viaPix,
		String comentario,
		Categoria categoria) {
}

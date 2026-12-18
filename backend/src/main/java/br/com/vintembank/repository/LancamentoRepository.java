package br.com.vintembank.repository;

import java.util.Optional;

import br.com.vintembank.entity.Lancamento;

public interface LancamentoRepository extends RepositorioSomenteInclusao<Lancamento, Long> {

	/** O lançamento que uma transação gerou numa conta. Usado para remontar o comprovante. */
	Optional<Lancamento> findByTransacaoIdAndContaId(Long transacaoId, Long contaId);

}

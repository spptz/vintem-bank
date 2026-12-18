package br.com.vintembank.repository;

import java.util.Optional;

import br.com.vintembank.entity.Transacao;

public interface TransacaoRepository extends RepositorioSomenteInclusao<Transacao, Long> {

	Optional<Transacao> findByChaveIdempotencia(String chaveIdempotencia);

}

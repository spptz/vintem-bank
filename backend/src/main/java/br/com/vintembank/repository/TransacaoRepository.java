package br.com.vintembank.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Transacao;

public interface TransacaoRepository extends RepositorioSomenteInclusao<Transacao, Long> {

	Optional<Transacao> findByChaveIdempotencia(String chaveIdempotencia);

	/** Quanto já saiu desta conta em transferências desde um momento (para o limite noturno). */
	@Query("""
			select coalesce(sum(t.valor), 0) from Transacao t
			where t.contaOrigem.id = :contaId and t.dataHora >= :desde""")
	BigDecimal somarEnviadoDesde(@Param("contaId") Long contaId, @Param("desde") Instant desde);

}

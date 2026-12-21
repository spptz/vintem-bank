package br.com.vintembank.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.dto.ContatosResponse;
import br.com.vintembank.entity.Transacao;

public interface TransacaoRepository extends RepositorioSomenteInclusao<Transacao, Long> {

	Optional<Transacao> findByChaveIdempotencia(String chaveIdempotencia);

	/** O estorno que devolveu esta transferência, se houver. */
	Optional<Transacao> findByEstornoDeId(Long transacaoId);

	/**
	 * Quanto já saiu desta conta em transferências desde um momento (para os limites). Um estorno não conta:
	 * quem o faz é o banco, e ele não pode tirar o limite de quem só devolveu o dinheiro.
	 */
	@Query("""
			select coalesce(sum(t.valor), 0) from Transacao t
			where t.contaOrigem.id = :contaId and t.dataHora >= :desde
				and t.tipo = br.com.vintembank.entity.TipoTransacao.TRANSFERENCIA""")
	BigDecimal somarEnviadoDesde(@Param("contaId") Long contaId, @Param("desde") Instant desde);

	/**
	 * As últimas pessoas diferentes para quem esta conta transferiu, da mais recente para a mais antiga.
	 * Ficam de fora as que já são contatos e as que não podem mais receber.
	 *
	 * O "group by" junta várias transferências para a mesma conta numa linha só; max(t.id) é a última delas.
	 */
	@Query("""
			select new br.com.vintembank.dto.ContatosResponse$Recente(titular.nome, destino.numero)
			from Transacao t join t.contaDestino destino join destino.usuario titular
			where t.contaOrigem.id = :contaId
				and t.tipo = br.com.vintembank.entity.TipoTransacao.TRANSFERENCIA
				and destino.status = br.com.vintembank.entity.StatusConta.ATIVA
				and not exists (
					select 1 from Contato c where c.conta.id = :contaId and c.contaContato.id = destino.id)
			group by destino.id, destino.numero, titular.nome
			order by max(t.id) desc""")
	List<ContatosResponse.Recente> destinatariosRecentes(@Param("contaId") Long contaId, Pageable quantos);

}

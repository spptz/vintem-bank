package br.com.vintembank.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.Lancamento;

/**
 * Somas para a tela de resumo. Quem soma é o banco: a API recebe poucas linhas, já prontas, e não cada
 * lançamento da conta.
 *
 * Duas consultas recebem "intervalos", um JSON como [{"inicio": "...", "fim": "..."}]. O JSON_TABLE o
 * transforma numa tabela, e uma consulta só responde por todos os dias ou meses do gráfico. Os limites de
 * cada intervalo já vêm convertidos de Brasília para UTC. Agrupar com MONTH(data_hora) usaria o mês em UTC,
 * e um Pix das 22h do dia 31 apareceria no mês seguinte.
 */
public interface ResumoRepository extends Repository<Lancamento, Long> {

	/** Quanto entrou (CREDITO) ou saiu (DEBITO) num intervalo. */
	interface Total {

		/** A posição do intervalo no JSON, a partir de 1. */
		int getPosicao();

		String getTipo();

		BigDecimal getTotal();

	}

	/** Para quem foi o dinheiro, somando todas as transferências do período para a mesma conta. */
	record TotalPorDestino(String nome, String conta, BigDecimal total, Long quantidade) {
	}

	/** @param categoria null junta as transferências sem categoria */
	record TotalPorCategoria(Categoria categoria, BigDecimal total, Long quantidade) {
	}

	record TotalEnviado(BigDecimal total, Long quantidade, Long pessoas) {
	}

	@Query("select min(l.dataHora) from Lancamento l where l.conta.id = :contaId")
	Optional<Instant> primeiroMovimento(@Param("contaId") Long contaId);

	@Query(nativeQuery = true, value = """
			SELECT i.posicao AS posicao, l.tipo AS tipo, SUM(l.valor) AS total
			FROM JSON_TABLE(:intervalos, '$[*]' COLUMNS (
					posicao FOR ORDINALITY,
					inicio DATETIME(6) PATH '$.inicio',
					fim DATETIME(6) PATH '$.fim')) i
				JOIN lancamento l ON l.data_hora >= i.inicio AND l.data_hora < i.fim
			WHERE l.conta_id = :contaId
			GROUP BY i.posicao, l.tipo""")
	List<Total> totais(@Param("contaId") Long contaId, @Param("intervalos") String intervalos);

	/**
	 * O saldo no fim de cada intervalo, na ordem deles: o "saldo depois" do último lançamento até ali.
	 * Um dia sem movimento repete o saldo do anterior. Antes do primeiro lançamento, o saldo era zero.
	 *
	 * Cada busca lê uma linha só, porque o índice idx_lancamento_conta_data já está nesta ordem.
	 */
	@Query(nativeQuery = true, value = """
			SELECT COALESCE((
				SELECT l.saldo_apos FROM lancamento l
				WHERE l.conta_id = :contaId AND l.data_hora < i.fim
				ORDER BY l.data_hora DESC, l.id DESC
				LIMIT 1), 0.00)
			FROM JSON_TABLE(:intervalos, '$[*]' COLUMNS (
					posicao FOR ORDINALITY,
					fim DATETIME(6) PATH '$.fim')) i
			ORDER BY i.posicao""")
	List<BigDecimal> saldosNoFim(@Param("contaId") Long contaId, @Param("intervalos") String intervalos);

	@Query("""
			select new br.com.vintembank.repository.ResumoRepository$TotalPorCategoria(
				c.categoria, sum(t.valor), count(t))
			from Transacao t left join CategoriaTransferencia c on c.transacaoId = t.id
			where t.contaOrigem.id = :contaId and t.dataHora >= :inicio and t.dataHora < :fim
			group by c.categoria""")
	List<TotalPorCategoria> porCategoria(@Param("contaId") Long contaId, @Param("inicio") Instant inicio,
			@Param("fim") Instant fim);

	@Query("""
			select new br.com.vintembank.repository.ResumoRepository$TotalPorDestino(
				titular.nome, destino.numero, sum(t.valor), count(t))
			from Transacao t join t.contaDestino destino join destino.usuario titular
			where t.contaOrigem.id = :contaId and t.dataHora >= :inicio and t.dataHora < :fim
			group by destino.id, destino.numero, titular.nome
			order by sum(t.valor) desc, destino.id""")
	List<TotalPorDestino> maioresDestinos(@Param("contaId") Long contaId, @Param("inicio") Instant inicio,
			@Param("fim") Instant fim, Pageable quantos);

	@Query("""
			select new br.com.vintembank.repository.ResumoRepository$TotalEnviado(
				coalesce(sum(t.valor), 0), count(t), count(distinct t.contaDestino.id))
			from Transacao t
			where t.contaOrigem.id = :contaId and t.dataHora >= :inicio and t.dataHora < :fim""")
	TotalEnviado totalEnviado(@Param("contaId") Long contaId, @Param("inicio") Instant inicio,
			@Param("fim") Instant fim);

}

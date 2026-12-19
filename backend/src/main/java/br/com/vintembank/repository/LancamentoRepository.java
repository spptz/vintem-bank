package br.com.vintembank.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Lancamento;

public interface LancamentoRepository extends RepositorioSomenteInclusao<Lancamento, Long> {

	/** O lançamento que uma transação gerou numa conta. Usado para remontar o comprovante. */
	Optional<Lancamento> findByTransacaoIdAndContaId(Long transacaoId, Long contaId);

	/**
	 * O extrato de uma conta num intervalo [inicio, fim), do mais recente para o mais antigo.
	 *
	 * - "select new ...LinhaDoExtrato(...)": monta o record direto na consulta (projeção).
	 * - "left join" na origem: depósito não tem conta de origem, e um join comum o deixaria de fora.
	 * - "order by l.dataHora desc, l.id desc": o id desempata lançamentos no mesmo instante
	 *   (as duas pontas de uma transferência), para a ordem ser sempre a mesma entre uma página e outra.
	 * - countQuery: para saber o total de itens, basta contar os lançamentos; os joins seriam trabalho à toa.
	 *
	 * O índice idx_lancamento_conta_data (conta_id, data_hora, id) atende esta consulta inteira.
	 */
	@Query(value = """
			select new br.com.vintembank.repository.LinhaDoExtrato(
				l.id, t.id, l.dataHora, l.tipo, t.tipo, l.valor, l.saldoApos,
				titularOrigem.nome, origem.numero, titularDestino.nome, destino.numero, t.viaPix, t.comentario)
			from Lancamento l
				join l.transacao t
				left join t.contaOrigem origem
				left join origem.usuario titularOrigem
				join t.contaDestino destino
				join destino.usuario titularDestino
			where l.conta.id = :contaId
				and l.dataHora >= :inicio
				and l.dataHora < :fim
			order by l.dataHora desc, l.id desc""",
			countQuery = """
			select count(l) from Lancamento l
			where l.conta.id = :contaId
				and l.dataHora >= :inicio
				and l.dataHora < :fim""")
	Page<LinhaDoExtrato> extrato(@Param("contaId") Long contaId, @Param("inicio") Instant inicio,
			@Param("fim") Instant fim, Pageable pagina);

}

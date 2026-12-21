package br.com.vintembank.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Notificacao;
import br.com.vintembank.entity.TipoNotificacao;

/** Toda leitura recebe "agora": um aviso com data no futuro ainda não existe para o dono da conta. */
public interface NotificacaoRepository extends Repository<Notificacao, Long> {

	Notificacao save(Notificacao notificacao);

	@Query(value = """
			select new br.com.vintembank.repository.LinhaDeNotificacao(
				n.id, n.tipo, n.valor, n.detalhe, n.apareceEm, n.lidaEm, t.id, t.valor, t.viaPix, titular.nome,
				titularDestino.nome)
			from Notificacao n
				left join n.transacao t
				left join t.contaOrigem origem
				left join origem.usuario titular
				left join t.contaDestino destino
				left join destino.usuario titularDestino
			where n.conta.id = :contaId and n.apareceEm <= :agora
			order by n.apareceEm desc, n.id desc""",
			countQuery = "select count(n) from Notificacao n where n.conta.id = :contaId and n.apareceEm <= :agora")
	Page<LinhaDeNotificacao> listar(@Param("contaId") Long contaId, @Param("agora") Instant agora, Pageable pagina);

	@Query("""
			select count(n) from Notificacao n
			where n.conta.id = :contaId and n.apareceEm <= :agora and n.lidaEm is null""")
	long contarNaoLidas(@Param("contaId") Long contaId, @Param("agora") Instant agora);

	@Modifying
	@Query("""
			update Notificacao n set n.lidaEm = :agora
			where n.conta.id = :contaId and n.apareceEm <= :agora and n.id <= :ate and n.lidaEm is null""")
	void marcarComoLidas(@Param("contaId") Long contaId, @Param("ate") Long ate, @Param("agora") Instant agora);

	/** Apaga um aviso que ainda não apareceu, porque o que ele anunciaria foi cancelado. */
	@Modifying
	@Query("delete from Notificacao n where n.conta.id = :contaId and n.tipo = :tipo and n.apareceEm > :agora")
	void apagarFuturas(@Param("contaId") Long contaId, @Param("tipo") TipoNotificacao tipo,
			@Param("agora") Instant agora);

	@Modifying
	@Query("delete from Notificacao n where n.apareceEm < :limite")
	int apagarAnterioresA(@Param("limite") Instant limite);

	/**
	 * Os ids dos avisos que já podem ir para os aparelhos, travados para esta transação. SKIP LOCKED pula os
	 * que outra rodada já pegou, em vez de esperar por eles: cada aviso é enviado uma vez só.
	 */
	@Query(nativeQuery = true, value = """
			SELECT id FROM notificacao WHERE push_pendente AND aparece_em <= :agora
			ORDER BY id LIMIT :quantos FOR UPDATE SKIP LOCKED""")
	List<Long> reservarParaPush(@Param("agora") Instant agora, @Param("quantos") int quantos);

	@Modifying
	@Query("update Notificacao n set n.pushPendente = false where n.id in :ids")
	void marcarPushFeito(@Param("ids") Collection<Long> ids);

	@Query("""
			select new br.com.vintembank.repository.LinhaParaPush(
				n.conta.id, n.id, n.tipo, n.valor, n.detalhe, n.apareceEm, t.id, t.valor, t.viaPix, titular.nome,
				titularDestino.nome)
			from Notificacao n
				left join n.transacao t
				left join t.contaOrigem origem
				left join origem.usuario titular
				left join t.contaDestino destino
				left join destino.usuario titularDestino
			where n.id in :ids
			order by n.id""")
	List<LinhaParaPush> paraPush(@Param("ids") Collection<Long> ids);

	@Modifying
	@Query("delete from Notificacao n where n.conta.id = :contaId")
	void apagarDaConta(@Param("contaId") Long contaId);

}

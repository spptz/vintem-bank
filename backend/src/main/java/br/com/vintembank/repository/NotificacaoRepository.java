package br.com.vintembank.repository;

import java.time.Instant;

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
				n.id, n.tipo, n.valor, n.detalhe, n.apareceEm, n.lidaEm, t.id, t.valor, t.viaPix, titular.nome)
			from Notificacao n
				left join n.transacao t
				left join t.contaOrigem origem
				left join origem.usuario titular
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

	@Modifying
	@Query("delete from Notificacao n where n.conta.id = :contaId")
	void apagarDaConta(@Param("contaId") Long contaId);

}

package br.com.vintembank.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.entity.InscricaoPush;

public interface InscricaoPushRepository extends Repository<InscricaoPush, Long> {

	/**
	 * Cria ou atualiza num comando só. Se o aparelho já estava inscrito em outra conta (alguém saiu sem
	 * desligar e outra pessoa entrou no mesmo navegador), ele passa para a conta de agora.
	 */
	@Modifying
	@Query(nativeQuery = true, value = """
			INSERT INTO inscricao_push (conta_id, endpoint, endpoint_hash, p256dh, auth, criada_em)
			VALUES (:contaId, :endpoint, :hash, :p256dh, :auth, :agora) AS nova
			ON DUPLICATE KEY UPDATE conta_id = nova.conta_id, p256dh = nova.p256dh, auth = nova.auth,
				criada_em = nova.criada_em""")
	void salvar(@Param("contaId") Long contaId, @Param("endpoint") String endpoint, @Param("hash") String hash,
			@Param("p256dh") String p256dh, @Param("auth") String auth, @Param("agora") Instant agora);

	/** Da mais nova para a mais antiga. */
	@Query("select i.id from InscricaoPush i where i.contaId = :contaId order by i.criadaEm desc, i.id desc")
	List<Long> idsDaConta(@Param("contaId") Long contaId);

	List<InscricaoPush> findByContaIdIn(Collection<Long> contaIds);

	@Modifying
	@Query(nativeQuery = true, value = "DELETE FROM inscricao_push WHERE conta_id = :contaId AND endpoint_hash = :hash")
	void apagar(@Param("contaId") Long contaId, @Param("hash") String hash);

	@Modifying
	@Query("delete from InscricaoPush i where i.id in :ids")
	void apagar(@Param("ids") Collection<Long> ids);

	/** O serviço de push avisou que o aparelho não existe mais. Chamado fora de qualquer transação. */
	@Transactional
	@Modifying
	@Query("delete from InscricaoPush i where i.id = :id")
	void apagarExpirada(@Param("id") Long id);

	@Modifying
	@Query("delete from InscricaoPush i where i.contaId = :contaId")
	void apagarDaConta(@Param("contaId") Long contaId);

}

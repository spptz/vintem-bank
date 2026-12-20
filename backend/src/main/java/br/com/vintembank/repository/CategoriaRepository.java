package br.com.vintembank.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.CategoriaTransferencia;

public interface CategoriaRepository extends Repository<CategoriaTransferencia, Long> {

	@Query("select c.categoria from CategoriaTransferencia c where c.transacaoId = :transacaoId")
	Optional<Categoria> daTransacao(@Param("transacaoId") Long transacaoId);

	/**
	 * Cria ou troca, num comando só. Com "busca e depois grava", dois pedidos simultâneos poderiam não achar
	 * nada, tentar inserir a mesma linha, e um deles daria erro.
	 */
	@Modifying
	@Query(nativeQuery = true, value = """
			INSERT INTO categoria_transferencia (transacao_id, categoria) VALUES (:transacaoId, :categoria)
			ON DUPLICATE KEY UPDATE categoria = :categoria""")
	void definir(@Param("transacaoId") Long transacaoId, @Param("categoria") String categoria);

	/** Todas as que esta conta deu às transferências que enviou. */
	@Modifying
	@Query("""
			delete from CategoriaTransferencia c
			where c.transacaoId in (select t.id from Transacao t where t.contaOrigem.id = :contaId)""")
	void apagarDaConta(@Param("contaId") Long contaId);

}

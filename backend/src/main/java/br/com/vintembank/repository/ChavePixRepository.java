package br.com.vintembank.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.ChavePix;
import br.com.vintembank.entity.TipoChavePix;

public interface ChavePixRepository extends JpaRepository<ChavePix, Long> {

	List<ChavePix> findByContaIdOrderById(Long contaId);

	long countByContaId(Long contaId);

	boolean existsByContaIdAndTipo(Long contaId, TipoChavePix tipo);

	/** Só acha a chave se ela for daquela conta: ninguém exclui a de outra pessoa trocando o id. */
	Optional<ChavePix> findByIdAndContaId(Long id, Long contaId);

	void deleteByContaId(Long contaId);

	/** A chave com a conta e o titular já carregados, numa consulta só. */
	@Query("""
			select c from ChavePix c join fetch c.conta conta join fetch conta.usuario
			where c.tipo = :tipo and c.valor = :valor""")
	Optional<ChavePix> buscarComTitular(@Param("tipo") TipoChavePix tipo, @Param("valor") String valor);

	/** De qual conta é a chave, sem carregar mais nada. */
	@Query("select c.conta.id from ChavePix c where c.tipo = :tipo and c.valor = :valor")
	Optional<Long> contaDaChave(@Param("tipo") TipoChavePix tipo, @Param("valor") String valor);

}

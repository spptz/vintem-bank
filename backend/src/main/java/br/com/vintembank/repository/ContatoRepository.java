package br.com.vintembank.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.vintembank.entity.Contato;

public interface ContatoRepository extends JpaRepository<Contato, Long> {

	/** Os contatos com o titular já carregado: uma consulta só, e não uma por contato. */
	@Query("""
			select c from Contato c join fetch c.contaContato outra join fetch outra.usuario titular
			where c.conta.id = :contaId
			order by coalesce(c.apelido, titular.nome), c.id""")
	List<Contato> listar(@Param("contaId") Long contaId);

	long countByContaId(Long contaId);

	boolean existsByContaIdAndContaContatoId(Long contaId, Long contaContatoId);

	/** Só acha o contato se ele for daquela lista: ninguém mexe no de outra pessoa trocando o id. */
	Optional<Contato> findByIdAndContaId(Long id, Long contaId);

	void deleteByContaId(Long contaId);

}

package br.com.vintembank.repository;

import java.util.Optional;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

/**
 * Repositório que só insere e lê. Diferente do JpaRepository, não tem delete nem saveAll:
 * quem tentar apagar uma transação ou um lançamento nem consegue compilar o código.
 *
 * Herda de Repository, a interface mais "vazia" do Spring Data, e declara só os métodos permitidos.
 * O @NoRepositoryBean diz ao Spring para não tentar criar um repositório para esta interface genérica.
 */
@NoRepositoryBean
public interface RepositorioSomenteInclusao<T, ID> extends Repository<T, ID> {

	<S extends T> S save(S entidade);

	Optional<T> findById(ID id);

}

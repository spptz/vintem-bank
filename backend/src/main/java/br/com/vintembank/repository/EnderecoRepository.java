package br.com.vintembank.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.vintembank.entity.Endereco;

/** O id é o do usuário: findById(usuarioId) devolve o endereço dele. */
public interface EnderecoRepository extends JpaRepository<Endereco, Long> {
}

package br.com.vintembank.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.vintembank.entity.FotoPerfil;

/** O id é o do usuário: findById(usuarioId) devolve a foto dele. */
public interface FotoPerfilRepository extends JpaRepository<FotoPerfil, Long> {
}

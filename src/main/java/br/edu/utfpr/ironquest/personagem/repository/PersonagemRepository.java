package br.edu.utfpr.ironquest.personagem.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.edu.utfpr.ironquest.personagem.domain.Personagem;

public interface PersonagemRepository extends JpaRepository<Personagem, Long> {

	@Override
	@EntityGraph(attributePaths = { "usuario", "atributos" })
	Optional<Personagem> findById(Long id);

	@EntityGraph(attributePaths = { "usuario", "atributos" })
	Optional<Personagem> findByUsuarioId(Long usuarioId);

	boolean existsByUsuarioId(Long usuarioId);

	/** Dono do personagem, para as regras de acesso. */
	@Query("select p.usuario.id from Personagem p where p.id = :id")
	Optional<Long> findUsuarioIdById(Long id);
}

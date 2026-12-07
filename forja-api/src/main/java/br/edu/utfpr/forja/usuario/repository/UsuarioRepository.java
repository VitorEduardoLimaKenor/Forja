package br.edu.utfpr.forja.usuario.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.utfpr.forja.usuario.domain.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	@EntityGraph(attributePaths = "papeis")
	List<Usuario> findAllByOrderByNomeAsc();

	@EntityGraph(attributePaths = "papeis")
	List<Usuario> findByAtivoOrderByNomeAsc(boolean ativo);

	@Override
	@EntityGraph(attributePaths = "papeis")
	Optional<Usuario> findById(Long id);

	/** Login: carrega papéis e permissões de uma vez para montar as authorities do token. */
	@EntityGraph(attributePaths = { "papeis", "papeis.permissoes" })
	Optional<Usuario> findByEmail(String email);

	@EntityGraph(attributePaths = { "papeis", "papeis.permissoes" })
	Optional<Usuario> findComPermissoesById(Long id);

	boolean existsByEmail(String email);

	boolean existsByEmailAndIdNot(String email, Long id);
}

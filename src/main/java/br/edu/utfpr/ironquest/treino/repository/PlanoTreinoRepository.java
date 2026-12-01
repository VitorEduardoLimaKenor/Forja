package br.edu.utfpr.ironquest.treino.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.edu.utfpr.ironquest.treino.domain.PlanoTreino;
import br.edu.utfpr.ironquest.treino.domain.ResponsaveisPlano;

public interface PlanoTreinoRepository extends JpaRepository<PlanoTreino, Long> {

	@EntityGraph(attributePaths = { "usuario", "autor", "itens", "itens.exercicio" })
	List<PlanoTreino> findByUsuarioIdOrderByNomeAsc(Long usuarioId);

	@Override
	@EntityGraph(attributePaths = { "usuario", "autor", "itens", "itens.exercicio" })
	Optional<PlanoTreino> findById(Long id);

	/** Dono e autor do plano, para as regras de acesso. O autor é opcional (left join). */
	@Query("""
			select new br.edu.utfpr.ironquest.treino.domain.ResponsaveisPlano(u.id, a.id)
			from PlanoTreino p join p.usuario u left join p.autor a
			where p.id = :id
			""")
	Optional<ResponsaveisPlano> findResponsaveisById(Long id);
}

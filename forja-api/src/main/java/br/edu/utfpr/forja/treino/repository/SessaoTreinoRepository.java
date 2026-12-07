package br.edu.utfpr.forja.treino.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.edu.utfpr.forja.treino.domain.SessaoTreino;
import br.edu.utfpr.forja.treino.domain.StatusSessao;
import br.edu.utfpr.forja.treino.repository.sessao.SessaoTreinoRepositoryQuery;

public interface SessaoTreinoRepository extends JpaRepository<SessaoTreino, Long>, SessaoTreinoRepositoryQuery {

	@Override
	@EntityGraph(attributePaths = { "usuario", "planoTreino", "series", "series.exercicio" })
	Optional<SessaoTreino> findById(Long id);

	boolean existsByUsuarioIdAndStatus(Long usuarioId, StatusSessao status);

	long countByUsuarioIdAndStatus(Long usuarioId, StatusSessao status);

	/** Dono da sessão, para as regras de acesso, sem carregar séries. */
	@Query("select s.usuario.id from SessaoTreino s where s.id = :id")
	Optional<Long> findUsuarioIdById(Long id);
}

package br.edu.utfpr.forja.progressao.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.utfpr.forja.progressao.domain.Recompensa;

public interface RecompensaRepository extends JpaRepository<Recompensa, Long> {

	List<Recompensa> findAllByOrderByNomeAsc();

	Optional<Recompensa> findFirstByNome(String nome);
}

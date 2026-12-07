package br.edu.utfpr.forja.treino.repository.sessao;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.edu.utfpr.forja.treino.domain.SessaoTreino;
import br.edu.utfpr.forja.treino.repository.filter.SessaoTreinoFilter;

/** Consulta customizada do repositório de sessões, implementada com Criteria API. */
public interface SessaoTreinoRepositoryQuery {

	Page<SessaoTreino> filtrar(SessaoTreinoFilter filtro, Pageable pageable);
}

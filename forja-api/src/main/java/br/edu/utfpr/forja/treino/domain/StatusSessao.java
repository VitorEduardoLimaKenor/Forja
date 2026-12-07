package br.edu.utfpr.forja.treino.domain;

/** Ciclo de vida da sessão: só sessões finalizadas geram recordes e progressão. */
public enum StatusSessao {
	EM_ANDAMENTO,
	FINALIZADA,
	CANCELADA
}

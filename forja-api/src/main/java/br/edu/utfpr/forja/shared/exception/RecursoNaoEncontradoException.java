package br.edu.utfpr.forja.shared.exception;

/** Recurso inexistente. Mapeada para HTTP 404. */
public class RecursoNaoEncontradoException extends ForjaException {

	public RecursoNaoEncontradoException(String recurso, Object id) {
		super("recurso.nao-encontrado", recurso, id);
	}
}

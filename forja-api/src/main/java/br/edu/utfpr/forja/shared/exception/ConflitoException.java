package br.edu.utfpr.forja.shared.exception;

/** Operação conflita com o estado atual (duplicidade, vínculo existente). Mapeada para HTTP 409. */
public class ConflitoException extends ForjaException {

	public ConflitoException(String codigoMensagem, Object... argumentos) {
		super(codigoMensagem, argumentos);
	}
}

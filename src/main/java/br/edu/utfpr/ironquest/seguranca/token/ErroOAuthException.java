package br.edu.utfpr.ironquest.seguranca.token;

/**
 * Falha no endpoint de token. Gera a resposta de erro do OAuth 2 (RFC 6749, seção 5.2):
 * {@code {"error": "invalid_grant", "error_description": "..."}}, com a descrição vinda de messages.properties.
 */
public class ErroOAuthException extends RuntimeException {

	/** Códigos de erro definidos pela RFC 6749. */
	public enum Codigo {
		INVALID_REQUEST, INVALID_CLIENT, INVALID_GRANT, UNAUTHORIZED_CLIENT, UNSUPPORTED_GRANT_TYPE, INVALID_SCOPE;

		public String valor() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private final Codigo codigo;
	private final String codigoMensagem;
	private final transient Object[] argumentos;

	public ErroOAuthException(Codigo codigo, String codigoMensagem, Object... argumentos) {
		super(codigo.valor() + ": " + codigoMensagem);
		this.codigo = codigo;
		this.codigoMensagem = codigoMensagem;
		this.argumentos = argumentos.clone();
	}

	public Codigo getCodigo() {
		return codigo;
	}

	public String getCodigoMensagem() {
		return codigoMensagem;
	}

	public Object[] getArgumentos() {
		return argumentos.clone();
	}
}

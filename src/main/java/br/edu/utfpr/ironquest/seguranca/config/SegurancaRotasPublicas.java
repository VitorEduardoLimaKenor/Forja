package br.edu.utfpr.ironquest.seguranca.config;

/** Rotas liberadas sem autenticação nos dois perfis de segurança. */
final class SegurancaRotasPublicas {

	/** Swagger UI e contrato OpenAPI. */
	static final String[] DOCUMENTACAO = {
		"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml"
	};

	private SegurancaRotasPublicas() {
	}
}

package br.edu.utfpr.ironquest.seguranca.token;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** Nomes das claims próprias do IronQuest nos tokens JWT. */
public final class ClaimsToken {

	/** {@code access} ou {@code refresh}: impede usar um refresh token como access token. */
	public static final String TIPO = "token_use";
	public static final String TIPO_ACCESS = "access";
	public static final String TIPO_REFRESH = "refresh";

	public static final String USUARIO_ID = "usuario_id";
	/** Nome do usuário (no curso, adicionado pelo {@code CustomTokenEnhancer}). */
	public static final String NOME = "nome";
	public static final String PAPEIS = "papeis";
	/** Permissões ({@code ROLE_...}), lidas como authorities pelo resource server. */
	public static final String AUTHORITIES = "authorities";
	public static final String SCOPE = "scope";
	public static final String CLIENT_ID = "client_id";
	/** Instante de emissão em milissegundos ({@code iat} só tem precisão de segundos); usado no logout. */
	public static final String EMITIDO_EM = "emitido_em";

	private ClaimsToken() {
	}

	/** Validador que aceita apenas tokens do tipo informado ({@code access} ou {@code refresh}). */
	public static OAuth2TokenValidator<Jwt> exigirTipo(String tipo) {
		OAuth2Error erro = new OAuth2Error("invalid_token", "O token não é um " + tipo + " token", null);
		return jwt -> tipo.equals(jwt.getClaimAsString(TIPO))
				? OAuth2TokenValidatorResult.success()
				: OAuth2TokenValidatorResult.failure(erro);
	}
}

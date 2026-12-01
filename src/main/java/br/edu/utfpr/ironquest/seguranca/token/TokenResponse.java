package br.edu.utfpr.ironquest.seguranca.token;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Resposta do endpoint de token no formato do OAuth 2 (RFC 6749, seção 5.1). O {@code refresh_token} é retirado do
 * corpo e enviado em cookie pelo {@link RefreshTokenCookiePostProcessor} (aula 08).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TokenResponse(
		@JsonProperty("access_token") String accessToken,
		@JsonProperty("token_type") String tokenType,
		@JsonProperty("refresh_token") String refreshToken,
		@JsonProperty("expires_in") long expiresIn,
		String scope,
		String jti) {

	/** Mesma resposta sem o refresh token (que passa a viajar no cookie). */
	public TokenResponse semRefreshToken() {
		return new TokenResponse(accessToken, tokenType, null, expiresIn, scope, jti);
	}
}

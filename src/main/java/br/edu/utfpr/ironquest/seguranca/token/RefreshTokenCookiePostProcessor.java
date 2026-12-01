package br.edu.utfpr.ironquest.seguranca.token;

import java.time.Duration;

import org.springframework.context.annotation.Profile;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import br.edu.utfpr.ironquest.seguranca.config.SegurancaProperties;

/**
 * Aula 08: move o refresh token do corpo da resposta para um cookie {@code HttpOnly}.
 * <p>
 * Assim o JavaScript do frontend nunca enxerga o refresh token (proteção contra XSS): o navegador guarda o cookie
 * e o envia sozinho, apenas para {@code /oauth/token}. O corpo continua trazendo o access token.
 */
@ControllerAdvice
@Profile("!basic-security")
public class RefreshTokenCookiePostProcessor implements ResponseBodyAdvice<TokenResponse> {

	public static final String NOME_COOKIE = "refreshToken";
	public static final String CAMINHO_COOKIE = "/oauth/token";

	private final SegurancaProperties propriedades;

	public RefreshTokenCookiePostProcessor(SegurancaProperties propriedades) {
		this.propriedades = propriedades;
	}

	@Override
	public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
		return returnType.getContainingClass() == TokenController.class
				&& returnType.getMethod() != null
				&& "emitir".equals(returnType.getMethod().getName());
	}

	@Override
	public TokenResponse beforeBodyWrite(TokenResponse body, MethodParameter returnType, MediaType contentType,
			Class<? extends HttpMessageConverter<?>> converterType, ServerHttpRequest request,
			ServerHttpResponse response) {
		if (body == null || body.refreshToken() == null) {
			return body;
		}
		response.getHeaders().add(HttpHeaders.SET_COOKIE,
				cookie(body.refreshToken(), propriedades.jwt().validadeRefreshToken()).toString());
		return body.semRefreshToken();
	}

	/** Cookie do refresh token; com validade zero, apaga o cookie (logout). */
	ResponseCookie cookie(String valor, Duration validade) {
		return ResponseCookie.from(NOME_COOKIE, valor)
				.httpOnly(true)
				.secure(propriedades.enableHttps())
				.path(CAMINHO_COOKIE)
				.maxAge(validade)
				.sameSite("Strict")
				.build();
	}
}

package br.edu.utfpr.ironquest.seguranca.token;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Aula 09: na renovação ({@code POST /oauth/token} com {@code grant_type=refresh_token}), copia o refresh token do
 * cookie para o parâmetro {@code refresh_token} da requisição. O frontend só envia o {@code grant_type}; o navegador
 * envia o cookie. Roda antes dos filtros do Spring Security.
 */
@Component
@Profile("!basic-security")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RefreshTokenCookiePreProcessorFilter extends OncePerRequestFilter {

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !RefreshTokenCookiePostProcessor.CAMINHO_COOKIE.equals(request.getRequestURI())
				|| !"POST".equalsIgnoreCase(request.getMethod());
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Optional<String> refreshToken = ClientesOAuth.GRANT_REFRESH_TOKEN.equals(request.getParameter("grant_type"))
				&& request.getParameter("refresh_token") == null
						? lerCookie(request)
						: Optional.empty();
		chain.doFilter(refreshToken.<HttpServletRequest>map(token -> new RequisicaoComRefreshToken(request, token))
				.orElse(request), response);
	}

	private static Optional<String> lerCookie(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return Optional.empty();
		}
		return Arrays.stream(cookies)
				.filter(cookie -> RefreshTokenCookiePostProcessor.NOME_COOKIE.equals(cookie.getName()))
				.map(Cookie::getValue)
				.findFirst();
	}

	/** Requisição original com o parâmetro {@code refresh_token} acrescentado. */
	static class RequisicaoComRefreshToken extends HttpServletRequestWrapper {

		private final Map<String, String[]> parametros;

		RequisicaoComRefreshToken(HttpServletRequest request, String refreshToken) {
			super(request);
			Map<String, String[]> copia = new LinkedHashMap<>(request.getParameterMap());
			copia.put("refresh_token", new String[] { refreshToken });
			this.parametros = Collections.unmodifiableMap(copia);
		}

		@Override
		public Map<String, String[]> getParameterMap() {
			return parametros;
		}

		@Override
		public String getParameter(String nome) {
			String[] valores = parametros.get(nome);
			return valores == null || valores.length == 0 ? null : valores[0];
		}

		@Override
		public String[] getParameterValues(String nome) {
			return parametros.get(nome);
		}

		@Override
		public Enumeration<String> getParameterNames() {
			return Collections.enumeration(parametros.keySet());
		}
	}
}

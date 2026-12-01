package br.edu.utfpr.ironquest.seguranca.cors;

import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Aula 10: CORS. Libera o frontend Angular (outra origem) para chamar a API, inclusive o endpoint de token.
 * <p>
 * O curso escreve um {@code CorsFilter} próprio. Aqui a mesma configuração é entregue ao Spring Security
 * ({@code http.cors(...)} nas cadeias de filtros), que responde ao preflight {@code OPTIONS} antes da autenticação.
 * {@code allowCredentials} é necessário para o navegador enviar e receber o cookie do refresh token.
 */
@Configuration
public class CorsConfig {

	private final List<String> origensPermitidas;

	public CorsConfig(@Value("${ironquest.cors.origens-permitidas}") List<String> origensPermitidas) {
		this.origensPermitidas = origensPermitidas;
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuracao = new CorsConfiguration();
		configuracao.setAllowedOrigins(origensPermitidas);
		configuracao.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuracao.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT));
		configuracao.setExposedHeaders(List.of(HttpHeaders.LOCATION, HttpHeaders.WWW_AUTHENTICATE));
		configuracao.setAllowCredentials(true);
		configuracao.setMaxAge(Duration.ofHours(1));

		UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
		fonte.registerCorsConfiguration("/api/**", configuracao);
		fonte.registerCorsConfiguration("/oauth/**", configuracao);
		fonte.registerCorsConfiguration("/tokens/**", configuracao);
		return fonte;
	}
}

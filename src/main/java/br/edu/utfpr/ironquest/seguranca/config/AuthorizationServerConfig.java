package br.edu.utfpr.ironquest.seguranca.config;

import java.io.IOException;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import br.edu.utfpr.ironquest.seguranca.token.ClientesOAuth;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Aula 04: servidor de autorização OAuth 2 com o fluxo password (Resource Owner Password Credentials).
 * <p>
 * Esta cadeia de filtros cuida só de {@code /oauth/token}: o cliente (ex.: Angular) se autentica com HTTP Basic
 * ({@code client_id:client_secret}) e o {@code TokenController} confere usuário e senha e emite os tokens.
 */
@Configuration
@Profile("!basic-security")
public class AuthorizationServerConfig {

	@Bean
	@Order(1)
	public SecurityFilterChain authorizationServerFilterChain(HttpSecurity http, ClientesOAuth clientes,
			PasswordEncoder passwordEncoder, JsonMapper json) throws Exception {
		DaoAuthenticationProvider autenticacaoClientes = new DaoAuthenticationProvider(
				clientes.comoUserDetailsService());
		autenticacaoClientes.setPasswordEncoder(passwordEncoder);
		AuthenticationEntryPoint clienteInvalido = clienteInvalido(json);

		http
				.securityMatcher("/oauth/token")
				.authorizeHttpRequests(regras -> regras.anyRequest().hasAuthority("CLIENTE_OAUTH"))
				.httpBasic(basic -> basic.authenticationEntryPoint(clienteInvalido))
				.authenticationManager(new ProviderManager(autenticacaoClientes))
				.exceptionHandling(erros -> erros.authenticationEntryPoint(clienteInvalido))
				.sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.cors(Customizer.withDefaults());
		return http.build();
	}

	/** Cliente ausente ou com segredo errado: 401 no formato de erro do OAuth 2 (RFC 6749, seção 5.2). */
	private static AuthenticationEntryPoint clienteInvalido(JsonMapper json) {
		return (requisicao, resposta, excecao) -> escrever(resposta, json, Map.of(
				"error", "invalid_client",
				"error_description", "Cliente OAuth não autenticado: informe client_id e client_secret via HTTP Basic"));
	}

	private static void escrever(HttpServletResponse resposta, JsonMapper json, Map<String, String> corpo)
			throws IOException {
		resposta.setStatus(HttpStatus.UNAUTHORIZED.value());
		resposta.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"IronQuest\"");
		resposta.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
		resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
		resposta.setCharacterEncoding("UTF-8");
		json.writeValue(resposta.getOutputStream(), corpo);
	}
}

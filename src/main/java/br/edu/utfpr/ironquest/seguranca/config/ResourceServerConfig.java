package br.edu.utfpr.ironquest.seguranca.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import br.edu.utfpr.ironquest.seguranca.web.RespostasSeguranca;

/**
 * Aula 04: resource server. Protege a API: toda requisição precisa de um access token JWT válido no cabeçalho
 * {@code Authorization: Bearer ...}, exceto o cadastro público de jogadores e a documentação.
 * <p>
 * O que cada usuário pode fazer é decidido pelo {@code @PreAuthorize} de cada endpoint (aula 12).
 */
@Configuration
@Profile("!basic-security")
public class ResourceServerConfig {

	@Bean
	@Order(2)
	public SecurityFilterChain resourceServerFilterChain(HttpSecurity http,
			JwtAuthenticationConverter jwtAuthenticationConverter, RespostasSeguranca respostas) throws Exception {
		http
				.authorizeHttpRequests(regras -> regras
						// Cadastro público: qualquer pessoa cria a própria conta de JOGADOR.
						.requestMatchers(HttpMethod.POST, "/api/usuarios").permitAll()
						.requestMatchers(SegurancaRotasPublicas.DOCUMENTACAO).permitAll()
						.requestMatchers("/error").permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(resourceServer -> resourceServer
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
						.authenticationEntryPoint(respostas.bearer())
						.accessDeniedHandler(respostas.acessoNegadoBearer()))
				.exceptionHandling(erros -> erros
						.authenticationEntryPoint(respostas.bearer())
						.accessDeniedHandler(respostas.acessoNegadoBearer()))
				.sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.cors(Customizer.withDefaults());
		return http.build();
	}
}

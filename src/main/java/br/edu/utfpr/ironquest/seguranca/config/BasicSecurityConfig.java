package br.edu.utfpr.ironquest.seguranca.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import br.edu.utfpr.ironquest.seguranca.usuario.AppUserDetailsService;
import br.edu.utfpr.ironquest.seguranca.web.RespostasSeguranca;

/**
 * Aulas 01 e 02: autenticação HTTP Basic, ativada pelo perfil {@code basic-security}:
 *
 * <pre>
 * ./mvnw spring-boot:run -Dspring-boot.run.profiles=basic-security
 * </pre>
 *
 * Cada requisição envia {@code Authorization: Basic base64(email:senha)}. Sem sessão no servidor (stateless).
 * Como não há cliente OAuth nesse modo, o usuário autenticado recebe os escopos {@code read} e {@code write}, e as
 * mesmas regras de {@code @PreAuthorize} continuam valendo.
 */
@Configuration
@Profile("basic-security")
public class BasicSecurityConfig {

	@Bean
	public SecurityFilterChain basicSecurityFilterChain(HttpSecurity http, AppUserDetailsService usuarios,
			PasswordEncoder passwordEncoder, RespostasSeguranca respostas) throws Exception {
		http
				.authorizeHttpRequests(regras -> regras
						.requestMatchers(HttpMethod.POST, "/api/usuarios").permitAll()
						.requestMatchers(SegurancaRotasPublicas.DOCUMENTACAO).permitAll()
						.requestMatchers("/error").permitAll()
						.anyRequest().authenticated())
				.httpBasic(basic -> basic.authenticationEntryPoint(respostas.basic()))
				.authenticationManager(autenticacaoComEscopos(usuarios, passwordEncoder))
				.exceptionHandling(erros -> erros
						.authenticationEntryPoint(respostas.basic())
						.accessDeniedHandler(respostas.acessoNegado()))
				.sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.cors(Customizer.withDefaults());
		return http.build();
	}

	/** Usuários do banco (aula 11), com os escopos read e write somados às permissões. */
	private static AuthenticationManager autenticacaoComEscopos(AppUserDetailsService usuarios,
			PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provedor = new DaoAuthenticationProvider(usuarios);
		provedor.setPasswordEncoder(passwordEncoder);
		provedor.setAuthoritiesMapper(permissoes -> {
			List<GrantedAuthority> authorities = new ArrayList<>(permissoes);
			authorities.add(new SimpleGrantedAuthority("SCOPE_read"));
			authorities.add(new SimpleGrantedAuthority("SCOPE_write"));
			return authorities;
		});
		return new ProviderManager(provedor);
	}
}

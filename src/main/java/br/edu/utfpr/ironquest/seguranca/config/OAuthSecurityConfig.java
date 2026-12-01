package br.edu.utfpr.ironquest.seguranca.config;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import br.edu.utfpr.ironquest.seguranca.token.ClaimsToken;
import br.edu.utfpr.ironquest.seguranca.usuario.AppUserDetailsService;

/**
 * Aulas 05 e 06: JWT. Perfil padrão ({@code oauth-security}; ativo sempre que {@code basic-security} não estiver).
 * <p>
 * Os tokens são JWT assinados com HMAC-SHA256 e a chave {@code ironquest.seguranca.jwt.chave-secreta} (no curso, a
 * chave "algaworks" do {@code JwtAccessTokenConverter}). O mesmo segredo assina (servidor de autorização) e valida
 * (resource server), pois os dois papéis estão na mesma aplicação.
 */
@Configuration
@Profile("!basic-security")
public class OAuthSecurityConfig {

	/** Chave HMAC compartilhada pelo emissor e pelo validador dos tokens. */
	@Bean
	public SecretKey chaveAssinaturaJwt(SegurancaProperties propriedades) {
		byte[] chave = propriedades.jwt().chaveSecreta().getBytes(StandardCharsets.UTF_8);
		return new SecretKeySpec(chave, "HmacSHA256");
	}

	@Bean
	public JwtEncoder jwtEncoder(SecretKey chaveAssinaturaJwt) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(chaveAssinaturaJwt));
	}

	/**
	 * Valida o access token recebido no cabeçalho {@code Authorization: Bearer}: assinatura, expiração, emissor e
	 * tipo. Um refresh token não é aceito como access token.
	 */
	@Bean
	public JwtDecoder jwtDecoder(SecretKey chaveAssinaturaJwt, SegurancaProperties propriedades) {
		NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(chaveAssinaturaJwt)
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		decodificador.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer(propriedades.jwt().emissor()),
				ClaimsToken.exigirTipo(ClaimsToken.TIPO_ACCESS)));
		return decodificador;
	}

	/**
	 * Converte as claims do token em authorities: {@code scope} vira {@code SCOPE_read}/{@code SCOPE_write} e
	 * {@code authorities} traz as permissões ({@code ROLE_...}) sem prefixo.
	 */
	@Bean
	public JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter escopos = new JwtGrantedAuthoritiesConverter();
		JwtGrantedAuthoritiesConverter permissoes = new JwtGrantedAuthoritiesConverter();
		permissoes.setAuthoritiesClaimName(ClaimsToken.AUTHORITIES);
		permissoes.setAuthorityPrefix("");

		JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
		conversor.setJwtGrantedAuthoritiesConverter(jwt -> {
			Collection<GrantedAuthority> authorities = new ArrayList<>(escopos.convert(jwt));
			authorities.addAll(permissoes.convert(jwt));
			return authorities;
		});
		return conversor;
	}

	/** Password flow (aula 04): confere e-mail e senha (BCrypt) dos usuários do banco. */
	@Bean
	public AuthenticationManager autenticacaoUsuarios(AppUserDetailsService usuarios,
			PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provedor = new DaoAuthenticationProvider(usuarios);
		provedor.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provedor);
	}
}

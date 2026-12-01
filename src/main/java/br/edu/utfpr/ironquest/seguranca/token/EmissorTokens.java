package br.edu.utfpr.ironquest.seguranca.token;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.context.annotation.Profile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import br.edu.utfpr.ironquest.seguranca.config.SegurancaProperties;
import br.edu.utfpr.ironquest.seguranca.config.SegurancaProperties.Cliente;
import br.edu.utfpr.ironquest.seguranca.token.ErroOAuthException.Codigo;
import br.edu.utfpr.ironquest.seguranca.usuario.AppUserDetailsService;
import br.edu.utfpr.ironquest.seguranca.usuario.UsuarioSistema;

/**
 * Aulas 06 e 07: emite o par access token + refresh token (ambos JWT) e renova o acesso a partir do refresh token.
 * <ul>
 * <li>Access token: curta duração (30 min), vai no cabeçalho {@code Authorization} de cada requisição e carrega
 * usuário, nome, papéis, permissões e escopos.</li>
 * <li>Refresh token: longa duração (24 h), só serve para pedir um novo access token em {@code /oauth/token}.
 * A cada renovação um novo refresh token é emitido (o curso usa {@code reuseRefreshTokens(false)}).</li>
 * </ul>
 */
@Component
@Profile("!basic-security")
public class EmissorTokens {

	private final JwtEncoder jwtEncoder;
	private final NimbusJwtDecoder decodificadorRefresh;
	private final AppUserDetailsService usuarios;
	private final SegurancaProperties.Jwt configuracao;
	private final Clock relogio;

	public EmissorTokens(JwtEncoder jwtEncoder, SecretKey chaveAssinaturaJwt, AppUserDetailsService usuarios,
			SegurancaProperties propriedades, Clock relogio) {
		this.jwtEncoder = jwtEncoder;
		this.usuarios = usuarios;
		this.configuracao = propriedades.jwt();
		this.relogio = relogio;
		this.decodificadorRefresh = NimbusJwtDecoder.withSecretKey(chaveAssinaturaJwt)
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		this.decodificadorRefresh.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer(configuracao.emissor()),
				ClaimsToken.exigirTipo(ClaimsToken.TIPO_REFRESH)));
	}

	/** Password flow e renovação: gera os dois tokens para o usuário, o cliente e os escopos concedidos. */
	public TokenResponse emitir(UsuarioSistema usuario, Cliente cliente, Set<String> escopos) {
		Instant instanteEmissao = relogio.instant();
		Instant agora = instanteEmissao.truncatedTo(ChronoUnit.SECONDS);
		String escopo = String.join(" ", new TreeSet<>(escopos));
		String jti = UUID.randomUUID().toString();

		JwtClaimsSet access = JwtClaimsSet.builder()
				.issuer(configuracao.emissor())
				.subject(usuario.getUsername())
				.issuedAt(agora)
				.expiresAt(agora.plus(configuracao.validadeAccessToken()))
				.id(jti)
				.claim(ClaimsToken.TIPO, ClaimsToken.TIPO_ACCESS)
				.claim(ClaimsToken.CLIENT_ID, cliente.id())
				.claim(ClaimsToken.SCOPE, escopo)
				.claim(ClaimsToken.USUARIO_ID, usuario.getUsuarioId())
				.claim(ClaimsToken.NOME, usuario.getNome())
				.claim(ClaimsToken.PAPEIS, List.copyOf(usuario.getPapeis()))
				.claim(ClaimsToken.AUTHORITIES, usuario.getAuthorities().stream()
						.map(GrantedAuthority::getAuthority)
						.sorted()
						.toList())
				.build();

		JwtClaimsSet refresh = JwtClaimsSet.builder()
				.issuer(configuracao.emissor())
				.subject(usuario.getUsername())
				.issuedAt(agora)
				.expiresAt(agora.plus(configuracao.validadeRefreshToken()))
				.id(UUID.randomUUID().toString())
				.claim(ClaimsToken.TIPO, ClaimsToken.TIPO_REFRESH)
				.claim(ClaimsToken.EMITIDO_EM, instanteEmissao.toEpochMilli())
				.claim(ClaimsToken.CLIENT_ID, cliente.id())
				.claim(ClaimsToken.SCOPE, escopo)
				.claim(ClaimsToken.USUARIO_ID, usuario.getUsuarioId())
				.build();

		return new TokenResponse(codificar(access), "bearer", codificar(refresh),
				configuracao.validadeAccessToken().toSeconds(), escopo, jti);
	}

	/**
	 * Aula 07: troca um refresh token válido por um novo par de tokens. O usuário é recarregado do banco, então
	 * desativação e mudança de permissões valem na próxima renovação. Um logout (aula 14) invalida os refresh tokens
	 * emitidos antes dele.
	 */
	public TokenResponse renovar(String refreshToken, Cliente cliente) {
		Jwt refresh = decodificarRefresh(refreshToken);
		if (!cliente.id().equals(refresh.getClaimAsString(ClaimsToken.CLIENT_ID))) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.refresh-token-de-outro-cliente");
		}

		UsuarioSistema usuario = carregarUsuario(refresh);
		if (!usuario.isEnabled()) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.usuario-inativo");
		}
		Instant revogadosEm = usuario.getTokensRevogadosEm();
		if (revogadosEm != null && emitidoEm(refresh).isBefore(revogadosEm)) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.refresh-token-revogado");
		}

		String escopoConcedido = refresh.getClaimAsString(ClaimsToken.SCOPE);
		Set<String> escopos = new TreeSet<>(escopoConcedido == null
				? List.of()
				: Arrays.asList(escopoConcedido.split(" ")));
		escopos.retainAll(cliente.escopos());
		return emitir(usuario, cliente, escopos);
	}

	private static Instant emitidoEm(Jwt refresh) {
		return refresh.getClaim(ClaimsToken.EMITIDO_EM) instanceof Number milissegundos
				? Instant.ofEpochMilli(milissegundos.longValue())
				: refresh.getIssuedAt();
	}

	private Jwt decodificarRefresh(String refreshToken) {
		try {
			return decodificadorRefresh.decode(refreshToken);
		}
		catch (JwtException ex) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.refresh-token-invalido");
		}
	}

	private UsuarioSistema carregarUsuario(Jwt refresh) {
		Object usuarioId = refresh.getClaim(ClaimsToken.USUARIO_ID);
		if (!(usuarioId instanceof Number id)) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.refresh-token-invalido");
		}
		try {
			return usuarios.carregarPorId(id.longValue());
		}
		catch (UsernameNotFoundException ex) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.refresh-token-invalido");
		}
	}

	private String codificar(JwtClaimsSet claims) {
		JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
		return jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
	}
}

package br.edu.utfpr.ironquest.seguranca.token;

import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.edu.utfpr.ironquest.seguranca.config.SegurancaProperties.Cliente;
import br.edu.utfpr.ironquest.seguranca.token.ErroOAuthException.Codigo;
import br.edu.utfpr.ironquest.seguranca.usuario.UsuarioSistema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Aulas 04 e 07: endpoint de token do servidor de autorização ({@code POST /oauth/token}).
 * <p>
 * O cliente se autentica com HTTP Basic e envia um formulário ({@code application/x-www-form-urlencoded}):
 * <ul>
 * <li>{@code grant_type=password&username=...&password=...} para fazer login;</li>
 * <li>{@code grant_type=refresh_token} para renovar o access token; o refresh token vem do cookie
 * ({@link RefreshTokenCookiePreProcessorFilter}).</li>
 * </ul>
 */
@RestController
@RequestMapping("/oauth/token")
@Profile("!basic-security")
@Tag(name = "Autenticação", description = "OAuth 2 (password flow) com JWT, refresh token em cookie e logout")
public class TokenController {

	private final AuthenticationManager autenticacaoUsuarios;
	private final ClientesOAuth clientes;
	private final EmissorTokens emissorTokens;

	public TokenController(AuthenticationManager autenticacaoUsuarios, ClientesOAuth clientes,
			EmissorTokens emissorTokens) {
		this.autenticacaoUsuarios = autenticacaoUsuarios;
		this.clientes = clientes;
		this.emissorTokens = emissorTokens;
	}

	@PostMapping(consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@Operation(summary = "Emite ou renova o access token (cliente via HTTP Basic)",
			description = "grant_type=password com username e password, ou grant_type=refresh_token (o refresh "
					+ "token vai no cookie refreshToken). O refresh token é devolvido apenas no cookie HttpOnly.",
			security = @SecurityRequirement(name = "cliente-oauth"))
	public ResponseEntity<TokenResponse> emitir(@RequestParam("grant_type") String grantType,
			@RequestParam(required = false) String username,
			@RequestParam(required = false) String password,
			@RequestParam(name = "refresh_token", required = false) String refreshToken,
			@RequestParam(required = false) String scope,
			Authentication autenticacaoCliente) {
		Cliente cliente = clientes.buscar(autenticacaoCliente.getName())
				.orElseThrow(() -> new ErroOAuthException(Codigo.INVALID_CLIENT, "oauth.cliente-invalido"));

		TokenResponse tokens = switch (grantType) {
			case ClientesOAuth.GRANT_PASSWORD -> login(cliente, username, password, scope);
			case ClientesOAuth.GRANT_REFRESH_TOKEN -> renovar(cliente, refreshToken);
			default -> throw new ErroOAuthException(Codigo.UNSUPPORTED_GRANT_TYPE, "oauth.grant-nao-suportado",
					grantType);
		};
		// RFC 6749, seção 5.1: respostas com tokens não podem ficar em cache.
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("Pragma", "no-cache").body(tokens);
	}

	/** Password flow: o usuário informa e-mail e senha ao próprio frontend, que os repassa aqui. */
	private TokenResponse login(Cliente cliente, String username, String password, String scope) {
		exigirGrant(cliente, ClientesOAuth.GRANT_PASSWORD);
		if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
			throw new ErroOAuthException(Codigo.INVALID_REQUEST, "oauth.credenciais-obrigatorias");
		}
		Set<String> escopos = escoposSolicitados(cliente, scope);
		try {
			Authentication autenticacao = autenticacaoUsuarios.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(username, password));
			return emissorTokens.emitir((UsuarioSistema) autenticacao.getPrincipal(), cliente, escopos);
		}
		catch (DisabledException ex) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.usuario-inativo");
		}
		catch (BadCredentialsException ex) {
			throw new ErroOAuthException(Codigo.INVALID_GRANT, "oauth.credenciais-invalidas");
		}
	}

	private TokenResponse renovar(Cliente cliente, String refreshToken) {
		exigirGrant(cliente, ClientesOAuth.GRANT_REFRESH_TOKEN);
		if (!StringUtils.hasText(refreshToken)) {
			throw new ErroOAuthException(Codigo.INVALID_REQUEST, "oauth.refresh-token-ausente");
		}
		return emissorTokens.renovar(refreshToken, cliente);
	}

	private static void exigirGrant(Cliente cliente, String grant) {
		if (!cliente.grants().contains(grant)) {
			throw new ErroOAuthException(Codigo.UNAUTHORIZED_CLIENT, "oauth.grant-nao-permitido", cliente.id(), grant);
		}
	}

	/** Sem {@code scope}, o cliente recebe todos os seus escopos; com ele, só pode pedir escopos que possui. */
	private static Set<String> escoposSolicitados(Cliente cliente, String scope) {
		if (!StringUtils.hasText(scope)) {
			return new TreeSet<>(cliente.escopos());
		}
		Set<String> solicitados = new TreeSet<>(Arrays.asList(scope.trim().split("\\s+")));
		if (!cliente.escopos().containsAll(solicitados)) {
			throw new ErroOAuthException(Codigo.INVALID_SCOPE, "oauth.escopo-invalido", scope);
		}
		return solicitados;
	}
}

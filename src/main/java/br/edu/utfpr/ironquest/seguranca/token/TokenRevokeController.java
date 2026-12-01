package br.edu.utfpr.ironquest.seguranca.token;

import java.time.Duration;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.utfpr.ironquest.seguranca.acesso.UsuarioLogado;
import br.edu.utfpr.ironquest.usuario.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Aula 14: logout ({@code DELETE /tokens/revoke}). No curso, o {@code TokenResource} apaga o cookie do refresh
 * token. Aqui, além disso, os refresh tokens emitidos até agora são revogados no servidor: um refresh token copiado
 * antes do logout não renova mais o acesso. O access token (JWT, sem estado) vale até expirar, por isso dura pouco.
 */
@RestController
@RequestMapping("/tokens")
@Profile("!basic-security")
@Tag(name = "Autenticação")
public class TokenRevokeController {

	private final UsuarioLogado usuarioLogado;
	private final UsuarioService usuarioService;
	private final RefreshTokenCookiePostProcessor cookies;

	public TokenRevokeController(UsuarioLogado usuarioLogado, UsuarioService usuarioService,
			RefreshTokenCookiePostProcessor cookies) {
		this.usuarioLogado = usuarioLogado;
		this.usuarioService = usuarioService;
		this.cookies = cookies;
	}

	@DeleteMapping("/revoke")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Logout: apaga o cookie do refresh token e revoga os refresh tokens já emitidos")
	public ResponseEntity<Void> revogar() {
		usuarioService.revogarTokens(usuarioLogado.id());
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, cookies.cookie("", Duration.ZERO).toString())
				.build();
	}
}

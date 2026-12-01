package br.edu.utfpr.ironquest.seguranca.acesso;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import br.edu.utfpr.ironquest.seguranca.token.ClaimsToken;
import br.edu.utfpr.ironquest.seguranca.usuario.UsuarioSistema;

/**
 * Quem está fazendo a requisição. Funciona nos dois perfis: no OAuth o id vem da claim {@code usuario_id} do JWT;
 * no Basic, do {@link UsuarioSistema} carregado do banco.
 */
@Component
public class UsuarioLogado {

	/** Id do usuário autenticado, ou vazio se a requisição é anônima. */
	public Optional<Long> idOpcional() {
		Authentication autenticacao = autenticacao();
		if (autenticacao == null) {
			return Optional.empty();
		}
		return switch (autenticacao.getPrincipal()) {
			case Jwt jwt when jwt.getClaim(ClaimsToken.USUARIO_ID) instanceof Number id -> Optional.of(id.longValue());
			case UsuarioSistema usuario -> Optional.of(usuario.getUsuarioId());
			default -> Optional.empty();
		};
	}

	/** Id do usuário autenticado; só use em endpoints que exigem autenticação. */
	public Long id() {
		return idOpcional().orElseThrow(() -> new IllegalStateException("Requisição sem usuário autenticado"));
	}

	public boolean possui(String authority) {
		Authentication autenticacao = autenticacao();
		return autenticacao != null && autenticacao.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.anyMatch(authority::equals);
	}

	public boolean ehAnonimo() {
		return autenticacao() == null;
	}

	private static Authentication autenticacao() {
		Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
		if (autenticacao == null || autenticacao instanceof AnonymousAuthenticationToken
				|| !autenticacao.isAuthenticated()) {
			return null;
		}
		return autenticacao;
	}
}

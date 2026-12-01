package br.edu.utfpr.ironquest.seguranca.usuario;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

/**
 * Usuário autenticado: o {@link User} do Spring Security com os dados do IronQuest que vão para o token
 * (id, nome e papéis). As authorities são as permissões dos papéis do usuário.
 */
public class UsuarioSistema extends User {

	private final Long usuarioId;
	private final String nome;
	private final Set<String> papeis;
	private final Instant tokensRevogadosEm;

	public UsuarioSistema(Long usuarioId, String nome, String email, String senhaHash, boolean ativo,
			Set<String> papeis, Instant tokensRevogadosEm, Collection<? extends GrantedAuthority> authorities) {
		super(email, senhaHash, ativo, true, true, true, authorities);
		this.usuarioId = usuarioId;
		this.nome = nome;
		this.papeis = Set.copyOf(papeis);
		this.tokensRevogadosEm = tokensRevogadosEm;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public String getNome() {
		return nome;
	}

	public Set<String> getPapeis() {
		return papeis;
	}

	/** Instante do último logout; refresh tokens anteriores a ele não valem mais. */
	public Instant getTokensRevogadosEm() {
		return tokensRevogadosEm;
	}
}

package br.edu.utfpr.ironquest.seguranca.usuario;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.edu.utfpr.ironquest.usuario.domain.Usuario;
import br.edu.utfpr.ironquest.usuario.service.UsuarioService;

/**
 * Aula 11: o login consulta os usuários do banco (tabela usuario), e não mais um usuário em memória. O e-mail é
 * o nome de usuário; as permissões dos papéis viram as authorities.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

	private final UsuarioService usuarioService;

	public AppUserDetailsService(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@Override
	public UsuarioSistema loadUserByUsername(String email) {
		String emailNormalizado = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
		return usuarioService.buscarParaAutenticacao(emailNormalizado)
				.map(AppUserDetailsService::paraUsuarioSistema)
				.orElseThrow(() -> new UsernameNotFoundException("Usuário e/ou senha incorretos"));
	}

	/** Renovação do token: recarrega o usuário pelo id para refletir desativação e mudança de permissões. */
	public UsuarioSistema carregarPorId(Long usuarioId) {
		return usuarioService.buscarParaAutenticacao(usuarioId)
				.map(AppUserDetailsService::paraUsuarioSistema)
				.orElseThrow(() -> new UsernameNotFoundException("Usuário " + usuarioId + " não encontrado"));
	}

	private static UsuarioSistema paraUsuarioSistema(Usuario usuario) {
		Set<String> papeis = usuario.getPapeis().stream()
				.map(papel -> papel.getNome().name())
				.collect(Collectors.toCollection(TreeSet::new));
		List<SimpleGrantedAuthority> permissoes = usuario.getCodigosPermissoes().stream()
				.map(SimpleGrantedAuthority::new)
				.toList();
		return new UsuarioSistema(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getSenhaHash(),
				usuario.isAtivo(), papeis, usuario.getTokensRevogadosEm(), permissoes);
	}
}

package br.edu.utfpr.ironquest.seguranca.acesso;

import java.util.Set;

import org.springframework.stereotype.Component;

import br.edu.utfpr.ironquest.personagem.service.PersonagemService;
import br.edu.utfpr.ironquest.treino.repository.filter.SessaoTreinoFilter;
import br.edu.utfpr.ironquest.treino.service.PlanoTreinoService;
import br.edu.utfpr.ironquest.treino.service.SessaoTreinoService;
import br.edu.utfpr.ironquest.usuario.domain.NomePapel;

/**
 * Desafio (aula 13): regras de posse usadas no {@code @PreAuthorize} como {@code @acesso.metodo(...)}.
 * <p>
 * A permissão diz <em>o que</em> o usuário pode fazer (ex.: {@code ROLE_REGISTRAR_TREINO}); a posse diz <em>de
 * quem</em>. Um jogador só mexe nos próprios dados. O treinador ({@code ROLE_ACOMPANHAR_JOGADORES}) consulta os
 * dados de qualquer jogador e monta planos para ele. O administrador ({@code ROLE_MODERAR_JOGADORES}) também corrige
 * treinos e personagens de qualquer jogador.
 * <p>
 * Se o recurso não existe, a regra libera a chamada para que o service responda 404, como antes da segurança.
 */
@Component("acesso")
public class ControleAcesso {

	static final String ACOMPANHAR_JOGADORES = "ROLE_ACOMPANHAR_JOGADORES";
	static final String MODERAR_JOGADORES = "ROLE_MODERAR_JOGADORES";
	static final String CADASTRAR_USUARIO = "ROLE_CADASTRAR_USUARIO";

	private final UsuarioLogado usuarioLogado;
	private final SessaoTreinoService sessaoTreinoService;
	private final PlanoTreinoService planoTreinoService;
	private final PersonagemService personagemService;

	public ControleAcesso(UsuarioLogado usuarioLogado, SessaoTreinoService sessaoTreinoService,
			PlanoTreinoService planoTreinoService, PersonagemService personagemService) {
		this.usuarioLogado = usuarioLogado;
		this.sessaoTreinoService = sessaoTreinoService;
		this.planoTreinoService = planoTreinoService;
		this.personagemService = personagemService;
	}

	// ---------- Usuário ----------

	public boolean ehOProprioUsuario(Long usuarioId) {
		return usuarioId != null && usuarioLogado.idOpcional().map(usuarioId::equals).orElse(false);
	}

	/** Consultar dados de treino do usuário: o próprio ou quem acompanha jogadores. */
	public boolean podeVerJogador(Long usuarioId) {
		return ehOProprioUsuario(usuarioId) || usuarioLogado.possui(ACOMPANHAR_JOGADORES);
	}

	/** Registrar treinos e manter o personagem do usuário: o próprio ou quem modera jogadores. */
	public boolean podeAlterarJogador(Long usuarioId) {
		return ehOProprioUsuario(usuarioId) || usuarioLogado.possui(MODERAR_JOGADORES);
	}

	/** Montar planos para o usuário: o próprio ou quem acompanha jogadores (treinador). */
	public boolean podeMontarPlanoPara(Long usuarioId) {
		return ehOProprioUsuario(usuarioId) || usuarioLogado.possui(ACOMPANHAR_JOGADORES);
	}

	/** Cadastro público só cria JOGADOR; outros papéis exigem {@code ROLE_CADASTRAR_USUARIO}. */
	public boolean podeAtribuirPapeis(Set<NomePapel> papeis) {
		boolean somenteJogador = papeis == null || papeis.stream().allMatch(NomePapel.JOGADOR::equals);
		return somenteJogador || usuarioLogado.possui(CADASTRAR_USUARIO);
	}

	/** Pesquisa geral de sessões: sem {@code usuarioId}, o controller restringe ao próprio usuário. */
	public boolean podePesquisarSessoes(SessaoTreinoFilter filtro) {
		return filtro == null || filtro.usuarioId() == null || podeVerJogador(filtro.usuarioId());
	}

	public boolean acompanhaJogadores() {
		return usuarioLogado.possui(ACOMPANHAR_JOGADORES);
	}

	// ---------- Sessão de treino ----------

	public boolean podeVerSessao(Long sessaoId) {
		return sessaoTreinoService.buscarIdDoUsuario(sessaoId).map(this::podeVerJogador).orElse(true);
	}

	public boolean podeAlterarSessao(Long sessaoId) {
		return sessaoTreinoService.buscarIdDoUsuario(sessaoId).map(this::podeAlterarJogador).orElse(true);
	}

	// ---------- Plano de treino ----------

	/** O dono, o autor do plano (treinador que o montou) ou quem acompanha jogadores. */
	public boolean podeVerPlano(Long planoId) {
		return planoTreinoService.buscarResponsaveis(planoId)
				.map(plano -> ehOProprioUsuario(plano.autorId()) || podeVerJogador(plano.usuarioId()))
				.orElse(true);
	}

	public boolean podeAlterarPlano(Long planoId) {
		return planoTreinoService.buscarResponsaveis(planoId)
				.map(plano -> ehOProprioUsuario(plano.autorId()) || podeMontarPlanoPara(plano.usuarioId()))
				.orElse(true);
	}

	/** O autor informado no plano deve ser quem está logado; indicar outra pessoa exige moderar jogadores. */
	public boolean podeIndicarAutor(Long autorId) {
		return autorId == null || ehOProprioUsuario(autorId) || usuarioLogado.possui(MODERAR_JOGADORES);
	}

	// ---------- Personagem ----------

	public boolean podeVerPersonagem(Long personagemId) {
		return personagemService.buscarIdDoUsuario(personagemId).map(this::podeVerJogador).orElse(true);
	}

	public boolean podeAlterarPersonagem(Long personagemId) {
		return personagemService.buscarIdDoUsuario(personagemId).map(this::podeAlterarJogador).orElse(true);
	}
}

package br.edu.utfpr.forja.personagem.service;

import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.forja.personagem.domain.Personagem;
import br.edu.utfpr.forja.personagem.event.PersonagemCriadoEvent;
import br.edu.utfpr.forja.personagem.repository.PersonagemRepository;
import br.edu.utfpr.forja.personagem.web.dto.PersonagemRequest;
import br.edu.utfpr.forja.personagem.web.dto.PersonagemResponse;
import br.edu.utfpr.forja.shared.exception.ConflitoException;
import br.edu.utfpr.forja.shared.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.forja.usuario.domain.Usuario;
import br.edu.utfpr.forja.usuario.service.UsuarioService;

@Service
@Transactional(readOnly = true)
public class PersonagemService {

	private final PersonagemRepository personagemRepository;
	private final UsuarioService usuarioService;
	private final ApplicationEventPublisher publisher;

	public PersonagemService(PersonagemRepository personagemRepository, UsuarioService usuarioService,
			ApplicationEventPublisher publisher) {
		this.personagemRepository = personagemRepository;
		this.usuarioService = usuarioService;
		this.publisher = publisher;
	}

	@Transactional
	public PersonagemResponse criar(Long usuarioId, PersonagemRequest request) {
		Usuario usuario = usuarioService.buscarAtivo(usuarioId);
		if (personagemRepository.existsByUsuarioId(usuarioId)) {
			throw new ConflitoException("personagem.ja-existe", usuarioId);
		}
		Personagem personagem = new Personagem(usuario, request.nome().trim(), request.objetivoPrincipal(),
				request.frequenciaSemanalAlvo());
		personagemRepository.save(personagem);
		publisher.publishEvent(new PersonagemCriadoEvent(personagem));
		return PersonagemResponse.de(personagem);
	}

	/** Dono do personagem (controle de acesso); vazio se o personagem não existe. */
	public Optional<Long> buscarIdDoUsuario(Long personagemId) {
		return personagemRepository.findUsuarioIdById(personagemId);
	}

	public PersonagemResponse buscar(Long id) {
		return PersonagemResponse.de(buscarEntidade(id));
	}

	public PersonagemResponse buscarPorUsuario(Long usuarioId) {
		return personagemRepository.findByUsuarioId(usuarioId)
				.map(PersonagemResponse::de)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Personagem do usuário", usuarioId));
	}

	@Transactional
	public PersonagemResponse atualizar(Long id, PersonagemRequest request) {
		Personagem personagem = buscarEntidade(id);
		personagem.definirPerfil(request.nome().trim(), request.objetivoPrincipal(), request.frequenciaSemanalAlvo());
		return PersonagemResponse.de(personagem);
	}

	/** Personagem do usuário, se ele já criou um (usado pelo motor de progressão). */
	public Optional<Personagem> buscarEntidadePorUsuario(Long usuarioId) {
		return personagemRepository.findByUsuarioId(usuarioId);
	}

	/** Ponto de acesso de outros módulos ao personagem. */
	public Personagem buscarEntidade(Long id) {
		return personagemRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Personagem", id));
	}
}

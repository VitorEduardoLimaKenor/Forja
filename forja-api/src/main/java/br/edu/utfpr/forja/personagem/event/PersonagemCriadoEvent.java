package br.edu.utfpr.forja.personagem.event;

import br.edu.utfpr.forja.personagem.domain.Personagem;

/** Publicado na criação do personagem. O motor de progressão gera as primeiras missões. */
public record PersonagemCriadoEvent(Personagem personagem) {
}

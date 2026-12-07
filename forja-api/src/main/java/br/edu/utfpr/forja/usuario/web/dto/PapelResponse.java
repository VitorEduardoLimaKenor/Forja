package br.edu.utfpr.forja.usuario.web.dto;

import br.edu.utfpr.forja.usuario.domain.NomePapel;
import br.edu.utfpr.forja.usuario.domain.Papel;

public record PapelResponse(Long id, NomePapel nome, String descricao) {

	public static PapelResponse de(Papel papel) {
		return new PapelResponse(papel.getId(), papel.getNome(), papel.getDescricao());
	}
}

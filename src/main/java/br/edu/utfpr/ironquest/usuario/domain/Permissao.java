package br.edu.utfpr.ironquest.usuario.domain;

import br.edu.utfpr.ironquest.shared.domain.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Permissão de acesso (ex.: {@code ROLE_CADASTRAR_CATALOGO}). Vira uma "authority" do Spring Security e é
 * conferida com {@code @PreAuthorize} nos controllers.
 */
@Entity
@Table(name = "permissao")
public class Permissao extends EntidadeBase {

	@Column(nullable = false, unique = true, length = 50)
	private String codigo;

	@Column(nullable = false)
	private String descricao;

	protected Permissao() {
	}

	public String getCodigo() {
		return codigo;
	}

	public String getDescricao() {
		return descricao;
	}
}

package br.edu.utfpr.ironquest.usuario.domain;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import br.edu.utfpr.ironquest.shared.domain.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "papel")
public class Papel extends EntidadeBase {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, unique = true, length = 30)
	private NomePapel nome;

	@Column(nullable = false)
	private String descricao;

	/** Permissões concedidas a quem tem este papel (tabela papel_permissao). */
	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "papel_permissao",
			joinColumns = @JoinColumn(name = "papel_id"),
			inverseJoinColumns = @JoinColumn(name = "permissao_id"))
	private Set<Permissao> permissoes = new HashSet<>();

	protected Papel() {
	}

	public NomePapel getNome() {
		return nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public Set<Permissao> getPermissoes() {
		return Collections.unmodifiableSet(permissoes);
	}
}

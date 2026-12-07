package br.edu.utfpr.forja.usuario.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AtualizarUsuarioRequest(
		@NotBlank @Size(max = 100) String nome,
		@NotBlank @Email @Size(max = 150) String email) {
}

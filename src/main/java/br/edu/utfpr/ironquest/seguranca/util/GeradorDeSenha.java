package br.edu.utfpr.ironquest.seguranca.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Aula 11: gera o hash BCrypt de uma senha para inserir em migrações (usuários iniciais) ou no application.yml
 * (segredo dos clientes OAuth). Uso: execute como Java Application, passando a senha como argumento.
 */
public final class GeradorDeSenha {

	private GeradorDeSenha() {
	}

	public static void main(String[] args) {
		String senha = args.length > 0 ? args[0] : "admin123";
		System.out.println(new BCryptPasswordEncoder().encode(senha));
	}
}

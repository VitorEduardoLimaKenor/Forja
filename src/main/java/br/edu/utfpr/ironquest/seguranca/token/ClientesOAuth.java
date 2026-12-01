package br.edu.utfpr.ironquest.seguranca.token;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.stereotype.Component;

import br.edu.utfpr.ironquest.seguranca.config.SegurancaProperties;
import br.edu.utfpr.ironquest.seguranca.config.SegurancaProperties.Cliente;

/**
 * Aula 04: clientes OAuth 2 cadastrados em memória (no curso, {@code clients.inMemory()} do
 * {@code AuthorizationServerConfig}). Cada aplicação se identifica com client_id e client_secret via HTTP Basic no
 * endpoint {@code /oauth/token}. Os clientes vêm de {@code ironquest.seguranca.clientes} no application.yml.
 */
@Component
@Profile("!basic-security")
public class ClientesOAuth {

	public static final String GRANT_PASSWORD = "password";
	public static final String GRANT_REFRESH_TOKEN = "refresh_token";

	private final Map<String, Cliente> clientesPorId;

	public ClientesOAuth(SegurancaProperties propriedades) {
		this.clientesPorId = propriedades.clientes().stream()
				.collect(Collectors.toUnmodifiableMap(Cliente::id, Function.identity()));
	}

	public Optional<Cliente> buscar(String clientId) {
		return Optional.ofNullable(clientesPorId.get(clientId));
	}

	/** Credenciais dos clientes para a autenticação HTTP Basic do endpoint de token. */
	public UserDetailsService comoUserDetailsService() {
		return new InMemoryUserDetailsManager(clientesPorId.values().stream()
				.map(cliente -> User.withUsername(cliente.id())
						.password(cliente.segredo())
						.authorities("CLIENTE_OAUTH")
						.build())
				.toList());
	}
}

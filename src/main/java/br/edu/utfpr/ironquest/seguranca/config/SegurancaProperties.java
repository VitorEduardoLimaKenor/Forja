package br.edu.utfpr.ironquest.seguranca.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configurações de segurança ({@code ironquest.seguranca.*} no application.yml). Equivale à
 * {@code AlgamoneyApiProperty} do curso.
 *
 * @param enableHttps marca o cookie do refresh token como {@code Secure}; ligue em produção (HTTPS)
 * @param jwt chave e validade dos tokens
 * @param clientes aplicações autorizadas a pedir tokens (cliente OAuth 2)
 */
@ConfigurationProperties("ironquest.seguranca")
public record SegurancaProperties(
		@DefaultValue("false") boolean enableHttps,
		Jwt jwt,
		List<Cliente> clientes) {

	public SegurancaProperties {
		clientes = clientes == null ? List.of() : List.copyOf(clientes);
	}

	/**
	 * @param chaveSecreta chave HMAC-SHA256 que assina os tokens; no mínimo 32 bytes
	 * @param emissor valor da claim {@code iss}
	 * @param validadeAccessToken validade do access token (o curso usa 1800 segundos)
	 * @param validadeRefreshToken validade do refresh token (o curso usa 24 horas)
	 */
	public record Jwt(
			String chaveSecreta,
			@DefaultValue("ironquest-api") String emissor,
			@DefaultValue("30m") Duration validadeAccessToken,
			@DefaultValue("24h") Duration validadeRefreshToken) {

		public Jwt {
			if (chaveSecreta == null || chaveSecreta.getBytes(StandardCharsets.UTF_8).length < 32) {
				throw new IllegalStateException(
						"ironquest.seguranca.jwt.chave-secreta deve ter no mínimo 32 bytes (HMAC-SHA256)");
			}
		}
	}

	/**
	 * Cliente OAuth 2 (ex.: o frontend Angular). O segredo fica guardado como hash BCrypt.
	 *
	 * @param id client_id
	 * @param segredo hash BCrypt do client_secret
	 * @param escopos escopos que o cliente pode pedir (read, write)
	 * @param grants fluxos permitidos (password, refresh_token)
	 */
	public record Cliente(String id, String segredo, Set<String> escopos, Set<String> grants) {

		public Cliente {
			escopos = escopos == null ? Set.of() : Set.copyOf(escopos);
			grants = grants == null ? Set.of() : Set.copyOf(grants);
		}
	}
}

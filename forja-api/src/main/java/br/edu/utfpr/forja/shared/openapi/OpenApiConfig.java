package br.edu.utfpr.forja.shared.openapi;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Metadados do documento OpenAPI. Guia e arquivos exportados: pasta swagger/ na raiz do projeto. */
@Configuration
public class OpenApiConfig {

	static final String OAUTH2 = "oauth2";
	static final String BEARER = "bearer-jwt";
	static final String CLIENTE_OAUTH = "cliente-oauth";

	@Bean
	public OpenAPI forjaOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("Forja API")
						.version("1.0.0")
						.description("RPG de progressão física baseado em treinos reais: cada treino finalizado vira "
								+ "experiência, nível, atributos, conquistas e dano no chefe. Segurança com OAuth 2 (password "
								+ "flow), JWT, refresh token em cookie, CORS e permissões de acesso por papel. Use o botão "
								+ "Authorize: e-mail e senha de um usuário, client_id angular e client_secret @ngul@r0."))
				.components(new Components()
						.addSecuritySchemes(OAUTH2, new SecurityScheme()
								.type(SecurityScheme.Type.OAUTH2)
								.description("Login pelo fluxo password: POST /oauth/token")
								.flows(new OAuthFlows().password(new OAuthFlow()
										.tokenUrl("/oauth/token")
										.refreshUrl("/oauth/token")
										.scopes(new Scopes()
												.addString("read", "Consultar recursos (GET)")
												.addString("write", "Criar, alterar e excluir recursos")))))
						.addSecuritySchemes(BEARER, new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT")
								.description("Access token obtido em /oauth/token"))
						.addSecuritySchemes(CLIENTE_OAUTH, new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("basic")
								.description("client_id e client_secret do cliente OAuth (ex.: angular / @ngul@r0)")))
				.security(List.of(
						new SecurityRequirement().addList(OAUTH2, List.of("read", "write")),
						new SecurityRequirement().addList(BEARER)));
	}
}

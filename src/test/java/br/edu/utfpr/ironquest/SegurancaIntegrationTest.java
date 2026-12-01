package br.edu.utfpr.ironquest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.Cookie;

/**
 * Checkpoint 3: autenticação (Basic → OAuth 2 → JWT), refresh token em cookie, CORS, permissões de acesso e logout.
 */
class SegurancaIntegrationTest extends TesteIntegracao {

	private static final String SENHA = "senhaForte123";

	// ---------- Aulas 04 a 06: OAuth 2 password flow e JWT ----------

	@Test
	void semTokenResponde401NoFormatoPadraoDeErro() throws Exception {
		anonimo.perform(get("/api/grupos-musculares"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")))
				.andExpect(jsonPath("$.title").value("Não autenticado"))
				.andExpect(jsonPath("$.erros[0].mensagemUsuario").value("Autentique-se para acessar este recurso"));
	}

	@Test
	void tokenInvalidoResponde401() throws Exception {
		anonimo.perform(get("/api/grupos-musculares").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")))
				.andExpect(jsonPath("$.erros[0].mensagemUsuario",
						containsString("O token de acesso é inválido ou expirou")));
	}

	@Test
	void loginEmiteJwtComUsuarioPermissoesEEscoposERefreshTokenSoNoCookie() throws Exception {
		MvcResult resultado = login(ADMIN, SENHA_ADMIN)
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
				.andExpect(jsonPath("$.token_type").value("bearer"))
				.andExpect(jsonPath("$.expires_in").value(1800))
				.andExpect(jsonPath("$.scope").value("read write"))
				.andExpect(jsonPath("$.refresh_token").doesNotExist())
				.andExpect(cookie().httpOnly("refreshToken", true))
				.andExpect(cookie().path("refreshToken", "/oauth/token"))
				.andExpect(cookie().secure("refreshToken", false))
				.andExpect(cookie().maxAge("refreshToken", 86400))
				.andReturn();

		Map<String, Object> claims = claimsDe(JsonPath.read(resultado.getResponse().getContentAsString(),
				"$.access_token"));
		assertThat(claims)
				.containsEntry("sub", ADMIN)
				.containsEntry("nome", "Administrador")
				.containsEntry("client_id", "angular")
				.containsEntry("scope", "read write")
				.containsEntry("token_use", "access")
				.containsEntry("papeis", List.of("ADMINISTRADOR"));
		assertThat(((Number) claims.get("usuario_id")).longValue()).isPositive();
		@SuppressWarnings("unchecked")
		List<String> authorities = (List<String>) claims.get("authorities");
		assertThat(authorities)
				.contains("ROLE_CADASTRAR_CATALOGO", "ROLE_MODERAR_JOGADORES")
				.hasSize(13);
	}

	@Test
	void senhaErradaRespondeInvalidGrant() throws Exception {
		login(ADMIN, "senhaErrada")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("invalid_grant"))
				.andExpect(jsonPath("$.error_description").value("Usuário inexistente ou senha inválida"));
	}

	@Test
	void clienteSemCredenciaisOuComSegredoErradoResponde401() throws Exception {
		anonimo.perform(formularioToken().param("grant_type", "password"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("invalid_client"));
		anonimo.perform(formularioToken().with(httpBasic("angular", "errado"))
				.param("grant_type", "password").param("username", ADMIN).param("password", SENHA_ADMIN))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("invalid_client"));
	}

	@Test
	void grantTypeDesconhecidoEEscopoInvalidoRespondem400() throws Exception {
		anonimo.perform(formularioToken().with(clienteAngular()).param("grant_type", "client_credentials"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("unsupported_grant_type"));
		anonimo.perform(formularioToken().with(clienteAngular()).param("grant_type", "password")
				.param("username", ADMIN).param("password", SENHA_ADMIN).param("scope", "read admin"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("invalid_scope"));
	}

	// ---------- Aulas 07 a 09: refresh token no cookie ----------

	@Test
	void renovaAccessTokenComORefreshTokenDoCookie() throws Exception {
		Cookie refresh = login(ADMIN, SENHA_ADMIN).andReturn().getResponse().getCookie("refreshToken");

		MvcResult renovacao = anonimo.perform(formularioToken().with(clienteAngular()).cookie(refresh)
				.param("grant_type", "refresh_token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.access_token").isNotEmpty())
				.andExpect(jsonPath("$.refresh_token").doesNotExist())
				.andExpect(cookie().exists("refreshToken"))
				.andReturn();

		String novoAccessToken = JsonPath.read(renovacao.getResponse().getContentAsString(), "$.access_token");
		anonimo.perform(get("/api/grupos-musculares").header(HttpHeaders.AUTHORIZATION, "Bearer " + novoAccessToken))
				.andExpect(status().isOk());
		// Rotação: o novo refresh token é diferente do anterior.
		assertThat(renovacao.getResponse().getCookie("refreshToken").getValue()).isNotEqualTo(refresh.getValue());
	}

	@Test
	void refreshTokenNaoServeComoAccessTokenEPrecisaDoCookie() throws Exception {
		Cookie refresh = login(ADMIN, SENHA_ADMIN).andReturn().getResponse().getCookie("refreshToken");

		anonimo.perform(get("/api/grupos-musculares").header(HttpHeaders.AUTHORIZATION, "Bearer " + refresh.getValue()))
				.andExpect(status().isUnauthorized());
		anonimo.perform(formularioToken().with(clienteAngular()).param("grant_type", "refresh_token"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("invalid_request"));
		anonimo.perform(formularioToken().with(httpBasic("mobile", "m0b1l30")).cookie(refresh)
				.param("grant_type", "refresh_token"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error_description").value("O refresh token foi emitido para outro cliente"));
	}

	// ---------- Aula 10: CORS ----------

	@Test
	void preflightCorsLiberaApenasOFrontendConfigurado() throws Exception {
		anonimo.perform(options("/oauth/token")
				.header(HttpHeaders.ORIGIN, "http://localhost:4200")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));

		anonimo.perform(options("/api/grupos-musculares")
				.header(HttpHeaders.ORIGIN, "http://site-malicioso.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isForbidden());
	}

	// ---------- Aulas 11 a 13: usuários do banco e permissões de acesso ----------

	@Test
	void clienteMobileSoTemEscopoDeLeitura() throws Exception {
		String token = JsonPath.read(anonimo.perform(formularioToken().with(httpBasic("mobile", "m0b1l30"))
				.param("grant_type", "password").param("username", ADMIN).param("password", SENHA_ADMIN))
				.andExpect(jsonPath("$.scope").value("read"))
				.andReturn().getResponse().getContentAsString(), "$.access_token");

		anonimo.perform(get("/api/grupos-musculares").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
		anonimo.perform(post("/api/grupos-musculares").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"nome\": \"Antebraço mobile\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Acesso negado"))
				.andExpect(jsonPath("$.erros[0].mensagemUsuario")
						.value("Você não tem permissão para realizar esta operação"));
	}

	@Test
	void cadastroPublicoSoCriaJogador() throws Exception {
		anonimo.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(novoUsuario(null)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.papeis[0]").value("JOGADOR"));
		anonimo.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
				.content(novoUsuario("ADMINISTRADOR")))
				.andExpect(status().isUnauthorized());

		String jogador = cadastrarPublicamente();
		como(jogador).postar("/api/usuarios", novoUsuario("TREINADOR")).andExpect(status().isForbidden());
		mvc.postar("/api/usuarios", novoUsuario("TREINADOR"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.papeis[0]").value("TREINADOR"));
	}

	@Test
	void jogadorSoAcessaOsPropriosDados() throws Exception {
		String emailA = cadastrarPublicamente();
		long jogadorA = idDoUsuario(emailA);
		long jogadorB = criarUsuario();
		long sessaoB = iniciarSessao(jogadorB, "{}");
		ClienteApi a = como(emailA);

		a.perform(get("/api/usuarios/" + jogadorA)).andExpect(status().isOk());
		a.perform(get("/api/usuarios/" + jogadorB)).andExpect(status().isForbidden());
		a.perform(get("/api/usuarios")).andExpect(status().isForbidden());

		long sessaoA = idDe(a.postar("/api/usuarios/" + jogadorA + "/sessoes-treino", "{}")
				.andExpect(status().isCreated()));
		a.postar("/api/sessoes-treino/" + sessaoA + "/series", """
				{"exercicioId": 1, "tipo": "TRABALHO", "repeticoes": 5, "cargaKg": 80}
				""").andExpect(status().isCreated());
		a.postar("/api/usuarios/" + jogadorB + "/sessoes-treino", "{}").andExpect(status().isForbidden());
		a.perform(get("/api/sessoes-treino/" + sessaoB)).andExpect(status().isForbidden());
		a.postar("/api/sessoes-treino/" + sessaoB + "/cancelar", "{}").andExpect(status().isForbidden());

		// Sem usuarioId, a pesquisa geral traz apenas as sessões do próprio jogador.
		a.perform(get("/api/sessoes-treino"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].usuario.id", everyItem(is((int) jogadorA))))
				.andExpect(jsonPath("$.content[*].id", not(hasItem((int) sessaoB))));
		a.perform(get("/api/sessoes-treino").param("usuarioId", String.valueOf(jogadorB)))
				.andExpect(status().isForbidden());

		// Catálogo: consulta liberada, cadastro e exclusão só para administradores.
		a.perform(get("/api/exercicios")).andExpect(status().isOk());
		a.postar("/api/grupos-musculares", "{\"nome\": \"Grupo do jogador\"}").andExpect(status().isForbidden());
		a.perform(delete("/api/exercicios/1")).andExpect(status().isForbidden());
		a.perform(put("/api/usuarios/" + jogadorA + "/ativo").contentType(MediaType.APPLICATION_JSON)
				.content("false")).andExpect(status().isForbidden());
	}

	@Test
	void treinadorAcompanhaJogadoresMasNaoRegistraTreinoPorEles() throws Exception {
		String emailTreinador = "treinador-" + UUID.randomUUID() + "@ironquest.dev";
		long treinadorId = idDe(mvc.postar("/api/usuarios", """
				{"nome": "Treinador", "email": "%s", "senha": "%s", "papeis": ["TREINADOR"]}
				""".formatted(emailTreinador, SENHA)));
		long jogador = criarUsuario();
		iniciarSessao(jogador, "{}");
		ClienteApi treinador = como(emailTreinador);

		treinador.perform(get("/api/usuarios/" + jogador + "/sessoes-treino"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page.totalElements").value(1));
		treinador.perform(get("/api/usuarios")).andExpect(status().isOk());
		long planoId = idDe(treinador.postar("/api/usuarios/" + jogador + "/planos-treino", """
				{"nome": "Ficha do treinador", "autorId": %d,
				 "itens": [{"exercicioId": 1, "seriesAlvo": 3, "repeticoesAlvo": 8}]}
				""".formatted(treinadorId)).andExpect(status().isCreated()));
		treinador.perform(get("/api/planos-treino/" + planoId)).andExpect(status().isOk());

		treinador.postar("/api/usuarios/" + jogador + "/sessoes-treino", "{}").andExpect(status().isForbidden());
		treinador.postar("/api/exercicios", """
				{"nome": "Exercício do treinador", "grupoMuscularId": 1, "tipo": "ISOLADO", "equipamento": "HALTER"}
				""").andExpect(status().isForbidden());
	}

	@Test
	void jogadorNaoPodeSeDizerMontadoPorOutroAutor() throws Exception {
		String email = cadastrarPublicamente();
		long jogador = idDoUsuario(email);
		como(email).postar("/api/usuarios/" + jogador + "/planos-treino", """
				{"nome": "Plano", "autorId": 1, "itens": [{"exercicioId": 1, "seriesAlvo": 3, "repeticoesAlvo": 8}]}
				""").andExpect(status().isForbidden());
	}

	@Test
	void usuarioInativoNaoFazLoginNemRenovaOToken() throws Exception {
		String email = cadastrarPublicamente();
		long usuarioId = idDoUsuario(email);
		Cookie refresh = login(email, SENHA).andReturn().getResponse().getCookie("refreshToken");

		mvc.perform(put("/api/usuarios/" + usuarioId + "/ativo").contentType(MediaType.APPLICATION_JSON).content("false"))
				.andExpect(status().isNoContent());

		login(email, SENHA)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("invalid_grant"))
				.andExpect(jsonPath("$.error_description").value("Usuário inativo"));
		renovar(refresh)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error_description").value("Usuário inativo"));
	}

	// ---------- Aula 14: logout ----------

	@Test
	void logoutApagaOCookieERevogaORefreshToken() throws Exception {
		String email = cadastrarPublicamente();
		MvcResult login = login(email, SENHA).andReturn();
		Cookie refresh = login.getResponse().getCookie("refreshToken");
		String accessToken = JsonPath.read(login.getResponse().getContentAsString(), "$.access_token");

		anonimo.perform(delete("/tokens/revoke")).andExpect(status().isUnauthorized());
		anonimo.perform(delete("/tokens/revoke").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge("refreshToken", 0))
				.andExpect(cookie().path("refreshToken", "/oauth/token"));

		renovar(refresh)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("invalid_grant"))
				.andExpect(jsonPath("$.error_description").value("Sessão encerrada por logout: faça login novamente"));
		// Um novo login volta a funcionar normalmente.
		Cookie novoRefresh = login(email, SENHA).andExpect(status().isOk()).andReturn().getResponse()
				.getCookie("refreshToken");
		renovar(novoRefresh).andExpect(status().isOk());
	}

	// ---------- Utilitários ----------

	private static MockHttpServletRequestBuilder formularioToken() {
		return post("/oauth/token").contentType(MediaType.APPLICATION_FORM_URLENCODED);
	}

	private ResultActions renovar(Cookie refresh) throws Exception {
		return anonimo.perform(formularioToken().with(clienteAngular()).cookie(refresh)
				.param("grant_type", "refresh_token"));
	}

	/** Cadastro público (sem token) de um jogador com a senha {@link #SENHA}; devolve o e-mail. */
	private String cadastrarPublicamente() throws Exception {
		String email = "jogador-" + UUID.randomUUID() + "@ironquest.dev";
		anonimo.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
				{"nome": "Jogador", "email": "%s", "senha": "%s"}
				""".formatted(email, SENHA)))
				.andExpect(status().isCreated());
		return email;
	}

	private long idDoUsuario(String email) {
		Object id = claimsDe(tokenDe(email, SENHA)).get("usuario_id");
		return ((Number) id).longValue();
	}

	private static String novoUsuario(String papel) {
		String papeis = papel == null ? "" : ", \"papeis\": [\"" + papel + "\"]";
		return """
				{"nome": "Novo", "email": "%s@ironquest.dev", "senha": "%s"%s}
				""".formatted(UUID.randomUUID(), SENHA, papeis);
	}

	/** Lê as claims do JWT (payload em Base64URL); a assinatura é conferida pela própria API. */
	private static Map<String, Object> claimsDe(String jwt) {
		String payload = new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[1]), StandardCharsets.UTF_8);
		return JsonPath.parse(payload).read("$");
	}
}

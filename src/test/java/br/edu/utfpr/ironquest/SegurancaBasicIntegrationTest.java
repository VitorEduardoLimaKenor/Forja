package br.edu.utfpr.ironquest;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Aulas 01 e 02: com o perfil {@code basic-security}, a API usa HTTP Basic com os usuários do banco e as mesmas
 * permissões do {@code @PreAuthorize}. O endpoint {@code /oauth/token} não existe nesse modo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("basic-security")
@Import(MySqlTestcontainersConfig.class)
class SegurancaBasicIntegrationTest {

	@Autowired
	private MockMvc mvc;

	@Test
	void exigeCredenciaisBasic() throws Exception {
		mvc.perform(get("/api/grupos-musculares"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Basic")))
				.andExpect(jsonPath("$.title").value("Não autenticado"));
		mvc.perform(get("/api/grupos-musculares").with(httpBasic("admin@ironquest.dev", "errada")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.erros[0].mensagemUsuario").value("Usuário inexistente ou senha inválida"));
	}

	@Test
	void aplicaAsPermissoesDoUsuarioDoBanco() throws Exception {
		mvc.perform(get("/api/grupos-musculares").with(httpBasic("admin@ironquest.dev", "admin123")))
				.andExpect(status().isOk());
		mvc.perform(get("/api/grupos-musculares").with(httpBasic("jogador@ironquest.dev", "jogador123")))
				.andExpect(status().isOk());
		mvc.perform(post("/api/grupos-musculares").with(httpBasic("jogador@ironquest.dev", "jogador123"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"nome\": \"Grupo via Basic\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void naoExpoeOEndpointDeToken() throws Exception {
		mvc.perform(post("/oauth/token").with(httpBasic("admin@ironquest.dev", "admin123"))
				.contentType(MediaType.APPLICATION_FORM_URLENCODED).param("grant_type", "password"))
				.andExpect(status().isNotFound());
	}
}

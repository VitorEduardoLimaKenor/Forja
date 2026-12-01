package br.edu.utfpr.ironquest;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

/**
 * Base dos testes de integração: contexto Spring completo, MockMvc e MySQL em container. Todas as classes
 * filhas compartilham o mesmo contexto e, portanto, o mesmo banco; cada teste cria seus próprios dados.
 * <p>
 * Checkpoint 3: as requisições de {@link #mvc} levam o access token do administrador (usuário inicial da migração
 * V7), obtido no endpoint real {@code /oauth/token}. Use {@link #anonimo} para requisições sem token e
 * {@link #como(String)} para agir com o token de outro usuário.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(MySqlTestcontainersConfig.class)
public abstract class TesteIntegracao {

	protected static final long SUPINO_RETO = 1;
	protected static final long AGACHAMENTO = 11;

	protected static final String ADMIN = "admin@ironquest.dev";
	protected static final String SENHA_ADMIN = "admin123";
	protected static final String CLIENTE_ANGULAR = "angular";
	protected static final String SEGREDO_ANGULAR = "@ngul@r0";

	/** Tokens por usuário, reaproveitados entre os testes (o access token vale 30 minutos). */
	private static final Map<String, String> TOKENS = new ConcurrentHashMap<>();

	/** Requisições sem token. */
	@Autowired
	protected MockMvc anonimo;

	/** Requisições autenticadas como administrador. */
	protected final ClienteApi mvc = new ClienteApi(() -> tokenDe(ADMIN, SENHA_ADMIN));

	protected ResultActions enviar(MockHttpServletRequestBuilder requisicao, String json) throws Exception {
		return mvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content(json));
	}

	protected ResultActions postar(String uri, String json) throws Exception {
		return enviar(post(uri), json);
	}

	protected long criarUsuario() throws Exception {
		return idDe(postar("/api/usuarios", """
				{"nome": "Jogador", "email": "%s@ironquest.dev", "senha": "senhaForte123"}
				""".formatted(UUID.randomUUID())));
	}

	protected long iniciarSessao(long usuarioId, String corpo) throws Exception {
		return idDe(postar("/api/usuarios/" + usuarioId + "/sessoes-treino", corpo));
	}

	protected ResultActions adicionarSerie(long sessaoId, long exercicioId, String tipo, int repeticoes,
			String carga) throws Exception {
		return postar("/api/sessoes-treino/" + sessaoId + "/series", """
				{"exercicioId": %d, "tipo": "%s", "repeticoes": %d, "cargaKg": %s}
				""".formatted(exercicioId, tipo, repeticoes, carga));
	}

	/** Login pelo password flow com o cliente Angular. */
	protected ResultActions login(String email, String senha) throws Exception {
		return anonimo.perform(post("/oauth/token")
				.with(clienteAngular())
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.param("grant_type", "password")
				.param("username", email)
				.param("password", senha));
	}

	protected static RequestPostProcessor clienteAngular() {
		return httpBasic(CLIENTE_ANGULAR, SEGREDO_ANGULAR);
	}

	protected String tokenDe(String email, String senha) {
		return TOKENS.computeIfAbsent(email, chave -> {
			try {
				String resposta = login(email, senha).andReturn().getResponse().getContentAsString();
				return JsonPath.read(resposta, "$.access_token");
			}
			catch (Exception ex) {
				throw new IllegalStateException("Falha no login de " + email, ex);
			}
		});
	}

	/** Cliente que age com o token do e-mail informado (o usuário precisa ter a senha {@code senhaForte123}). */
	protected ClienteApi como(String email) {
		return new ClienteApi(() -> tokenDe(email, "senhaForte123"));
	}

	protected static long idDe(ResultActions resultado) throws Exception {
		Number id = JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.id");
		return id.longValue();
	}

	/** Executa requisições com {@code Authorization: Bearer <token>}. */
	protected class ClienteApi {

		private final Supplier<String> token;

		ClienteApi(Supplier<String> token) {
			this.token = token;
		}

		public ResultActions perform(MockHttpServletRequestBuilder requisicao) throws Exception {
			return anonimo.perform(requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + token.get()));
		}

		public ResultActions postar(String uri, String json) throws Exception {
			return perform(post(uri).contentType(MediaType.APPLICATION_JSON).content(json));
		}
	}
}

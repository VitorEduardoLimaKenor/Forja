package br.edu.utfpr.forja;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/**
 * Motor de progressão: experiência, níveis, atributos, conquistas, missão semanal e chefe a partir de treinos
 * reais registrados pela API.
 */
class ProgressaoIntegrationTest extends TesteIntegracao {

	@Test
	void treinosFinalizadosEvoluemOPersonagem() throws Exception {
		long usuarioId = criarUsuario();
		long personagemId = idDe(postar("/api/usuarios/" + usuarioId + "/personagem", """
				{"nome": "Brasa", "objetivoPrincipal": "FORCA", "frequenciaSemanalAlvo": 3}
				""").andExpect(status().isCreated()));

		// Personagem novo já recebe a missão da semana e o chefe.
		mvc.perform(get("/api/personagens/" + personagemId + "/missoes").param("status", "ATIVA"))
				.andExpect(jsonPath("$[*].tipo", containsInAnyOrder("SEMANAL", "CHEFE")))
				.andExpect(jsonPath("$[?(@.tipo == 'CHEFE')].vidaRestanteChefe", contains(8000)));

		// Treino 1: 5×100 no supino e 5×120 no agachamento = 1.100 kg.
		long sessao1 = iniciarSessao(usuarioId, "{}");
		adicionarSerie(sessao1, SUPINO_RETO, "TRABALHO", 5, "100");
		adicionarSerie(sessao1, AGACHAMENTO, "TRABALHO", 5, "120");
		postar("/api/sessoes-treino/" + sessao1 + "/finalizar", "{}").andExpect(status().isOk());

		// 50 + 11 (volume) + 10 (séries) + 50 (conquista Primeiro passo) = 121: nível 2.
		mvc.perform(get("/api/personagens/" + personagemId))
				.andExpect(jsonPath("$.experienciaTotal").value(121))
				.andExpect(jsonPath("$.nivel").value(2))
				.andExpect(jsonPath("$.sequenciaAtual").value(1))
				.andExpect(jsonPath("$.atributos[?(@.tipo == 'FORCA')].experiencia", contains(20)))
				.andExpect(jsonPath("$.atributos[?(@.tipo == 'DISCIPLINA')].experiencia", contains(25)));
		mvc.perform(get("/api/personagens/" + personagemId + "/missoes").param("status", "ATIVA"))
				.andExpect(jsonPath("$[?(@.tipo == 'CHEFE')].vidaRestanteChefe", contains(6900)))
				.andExpect(jsonPath("$[?(@.tipo == 'SEMANAL')].objetivos[0].valorAtual", contains(1.0)));

		// Reenviar a finalização não premia de novo.
		postar("/api/sessoes-treino/" + sessao1 + "/finalizar", "{}").andExpect(status().isOk());
		mvc.perform(get("/api/personagens/" + personagemId)).andExpect(jsonPath("$.experienciaTotal").value(121));

		// Treino 2: supino 5×110 supera os 3 recordes do supino.
		long sessao2 = iniciarSessao(usuarioId, "{}");
		adicionarSerie(sessao2, SUPINO_RETO, "TRABALHO", 5, "110");
		postar("/api/sessoes-treino/" + sessao2 + "/finalizar", "{}").andExpect(status().isOk());

		// 121 + 60 (treino) + 75 (3 recordes) + 100 (Tomo da Força) = 356: nível 3.
		mvc.perform(get("/api/personagens/" + personagemId))
				.andExpect(jsonPath("$.experienciaTotal").value(356))
				.andExpect(jsonPath("$.nivel").value(3))
				.andExpect(jsonPath("$.atributos[?(@.tipo == 'FORCA')].nivel", contains(2)));
		mvc.perform(get("/api/personagens/" + personagemId + "/conquistas"))
				.andExpect(jsonPath("$[*].codigo", containsInAnyOrder("PRIMEIRO_TREINO", "PRIMEIRO_RECORDE")));
		mvc.perform(get("/api/personagens/" + personagemId + "/eventos"))
				.andExpect(jsonPath("$[*].tipo", hasItem("NIVEL_ALCANCADO")))
				.andExpect(jsonPath("$[*].tipo", hasItem("ATRIBUTO_EVOLUIDO")))
				.andExpect(jsonPath("$[*].tipo", hasItem("RECORDE_PESSOAL")))
				.andExpect(jsonPath("$[?(@.tipo == 'NIVEL_ALCANCADO')]", hasSize(2)));
	}
}

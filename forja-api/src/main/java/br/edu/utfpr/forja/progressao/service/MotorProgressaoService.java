package br.edu.utfpr.forja.progressao.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.forja.personagem.domain.Personagem;
import br.edu.utfpr.forja.personagem.domain.TipoAtributo;
import br.edu.utfpr.forja.personagem.event.PersonagemCriadoEvent;
import br.edu.utfpr.forja.personagem.service.PersonagemService;
import br.edu.utfpr.forja.progressao.domain.Conquista;
import br.edu.utfpr.forja.progressao.domain.ConquistaPersonagem;
import br.edu.utfpr.forja.progressao.domain.EventoProgressao;
import br.edu.utfpr.forja.progressao.domain.MetricaObjetivo;
import br.edu.utfpr.forja.progressao.domain.Missao;
import br.edu.utfpr.forja.progressao.domain.Objetivo;
import br.edu.utfpr.forja.progressao.domain.Recompensa;
import br.edu.utfpr.forja.progressao.domain.RegrasProgressao;
import br.edu.utfpr.forja.progressao.domain.RegrasProgressao.ResumoTreino;
import br.edu.utfpr.forja.progressao.domain.StatusMissao;
import br.edu.utfpr.forja.progressao.domain.TipoEvento;
import br.edu.utfpr.forja.progressao.domain.TipoMissao;
import br.edu.utfpr.forja.progressao.repository.ConquistaPersonagemRepository;
import br.edu.utfpr.forja.progressao.repository.ConquistaRepository;
import br.edu.utfpr.forja.progressao.repository.EventoProgressaoRepository;
import br.edu.utfpr.forja.progressao.repository.MissaoRepository;
import br.edu.utfpr.forja.progressao.repository.RecompensaRepository;
import br.edu.utfpr.forja.treino.domain.Serie;
import br.edu.utfpr.forja.treino.domain.SessaoTreino;
import br.edu.utfpr.forja.treino.event.SessaoFinalizadaEvent;
import br.edu.utfpr.forja.treino.service.SessaoTreinoService;

/**
 * Motor de progressão: transforma cada treino finalizado em experiência, níveis, atributos, conquistas e avanço
 * nas missões. Roda na mesma transação da finalização (evento síncrono). Cada recompensa vira um
 * {@link EventoProgressao} com chave de idempotência única, o que impede premiar duas vezes a mesma origem.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class MotorProgressaoService {

	static final String RECOMPENSA_MISSAO_SEMANAL = "Bolsa de experiência média";
	static final String RECOMPENSA_CHEFE = "Espólio do Chefe";
	static final String NOME_CHEFE = "Golem de Ferro";

	private final PersonagemService personagemService;
	private final SessaoTreinoService sessaoTreinoService;
	private final EventoProgressaoRepository eventoRepository;
	private final ConquistaRepository conquistaRepository;
	private final ConquistaPersonagemRepository conquistaPersonagemRepository;
	private final MissaoRepository missaoRepository;
	private final RecompensaRepository recompensaRepository;
	private final Clock relogio;

	public MotorProgressaoService(PersonagemService personagemService, SessaoTreinoService sessaoTreinoService,
			EventoProgressaoRepository eventoRepository, ConquistaRepository conquistaRepository,
			ConquistaPersonagemRepository conquistaPersonagemRepository, MissaoRepository missaoRepository,
			RecompensaRepository recompensaRepository, Clock relogio) {
		this.personagemService = personagemService;
		this.sessaoTreinoService = sessaoTreinoService;
		this.eventoRepository = eventoRepository;
		this.conquistaRepository = conquistaRepository;
		this.conquistaPersonagemRepository = conquistaPersonagemRepository;
		this.missaoRepository = missaoRepository;
		this.recompensaRepository = recompensaRepository;
		this.relogio = relogio;
	}

	/** Personagem novo já começa com a missão da semana e um chefe para enfrentar. */
	@EventListener
	public void aoCriarPersonagem(PersonagemCriadoEvent evento) {
		garantirMissoes(evento.personagem(), agora());
	}

	@EventListener
	public void aoFinalizarSessao(SessaoFinalizadaEvent evento) {
		SessaoTreino sessao = evento.sessao();
		personagemService.buscarEntidadePorUsuario(sessao.getUsuario().getId())
				.ifPresent(personagem -> processar(personagem, sessao, evento.recordesSuperados()));
	}

	private void processar(Personagem personagem, SessaoTreino sessao, int recordesSuperados) {
		Instant momento = sessao.getFinalizadaEm();
		Premiacao premiacao = new Premiacao(personagem, sessao, momento);

		personagem.registrarTreino(sessao.getDataTreino());
		ResumoTreino resumo = ResumoTreino.de(sessao.getSeries(), sessao.getVolumeTotalKg());

		int experiencia = RegrasProgressao.experienciaDoTreino(resumo);
		premiacao.experiencia(TipoEvento.EXPERIENCIA_GANHA, "TREINO_FINALIZADO",
				"Treino finalizado: %d de base, %d pelo volume de %s kg e %d por %d séries de trabalho".formatted(
						RegrasProgressao.EXPERIENCIA_BASE_TREINO, RegrasProgressao.experienciaDoVolume(resumo),
						resumo.volumeKg().stripTrailingZeros().toPlainString(),
						RegrasProgressao.experienciaDasSeries(resumo), resumo.seriesTrabalho()),
				experiencia, "sessao-%d-experiencia".formatted(sessao.getId()), null, null);

		if (recordesSuperados > 0) {
			premiacao.experiencia(TipoEvento.RECORDE_PESSOAL, "RECORDE_SUPERADO",
					"%d recorde(s) pessoal(is) superado(s)".formatted(recordesSuperados),
					recordesSuperados * RegrasProgressao.EXPERIENCIA_POR_RECORDE,
					"sessao-%d-recordes".formatted(sessao.getId()), null, null);
		}

		RegrasProgressao.pontosDeAtributo(resumo, recordesSuperados, personagem.getSequenciaAtual())
				.forEach(premiacao::atributo);

		avaliarConquistas(premiacao, sessao, recordesSuperados);
		avancarMissoes(premiacao, sessao);
		premiacao.registrarEvolucoes();
		garantirMissoes(personagem, momento);
	}

	private void avaliarConquistas(Premiacao premiacao, SessaoTreino sessao, int recordesSuperados) {
		Personagem personagem = premiacao.personagem;
		long finalizadas = sessaoTreinoService.contarFinalizadas(sessao.getUsuario().getId());
		concederSe(finalizadas >= 1, "PRIMEIRO_TREINO", premiacao);
		concederSe(finalizadas >= 10, "DEZ_SESSOES", premiacao);
		concederSe(recordesSuperados > 0, "PRIMEIRO_RECORDE", premiacao);
		concederSe(personagem.getSequenciaAtual() >= 7, "SEQUENCIA_7", premiacao);
		concederSe(sessao.getVolumeTotalKg().compareTo(BigDecimal.valueOf(10_000)) >= 0, "VOLUME_10T", premiacao);
	}

	private void concederSe(boolean criterioAtendido, String codigo, Premiacao premiacao) {
		if (!criterioAtendido) {
			return;
		}
		conquistaRepository.findByCodigo(codigo)
				.filter(conquista -> !conquistaPersonagemRepository
						.existsByPersonagemIdAndConquistaId(premiacao.personagem.getId(), conquista.getId()))
				.ifPresent(conquista -> {
					conquistaPersonagemRepository
							.save(new ConquistaPersonagem(premiacao.personagem, conquista, premiacao.momento));
					premiacao.recompensa(TipoEvento.CONQUISTA_OBTIDA, "CONQUISTA_" + conquista.getCodigo(),
							"Conquista obtida: " + conquista.getNome(), conquista.getRecompensa(),
							"personagem-%d-conquista-%s".formatted(premiacao.personagem.getId(), codigo), null,
							conquista);
				});
	}

	private void avancarMissoes(Premiacao premiacao, SessaoTreino sessao) {
		List<Serie> trabalho = sessao.getSeries().stream().filter(Serie::isTrabalho).toList();
		for (Missao missao : missaoRepository.findByPersonagemIdAndStatus(premiacao.personagem.getId(),
				StatusMissao.ATIVA)) {
			if (missao.encerrarSeVencida(premiacao.momento)) {
				continue;
			}
			for (Objetivo objetivo : missao.getObjetivos()) {
				objetivo.registrar(valorPara(objetivo, sessao, trabalho));
			}
			missao.causarDano(sessao.getVolumeTotalKg().intValue());
			if (missao.concluirSeCumprida(premiacao.momento)) {
				premiacao.recompensa(TipoEvento.MISSAO_CONCLUIDA, "MISSAO_" + missao.getTipo(),
						(missao.isChefe() ? "Chefe derrotado: " : "Missão concluída: ") + missao.getTitulo(),
						missao.getRecompensa(), "missao-%d-concluida".formatted(missao.getId()), missao, null);
			}
		}
	}

	private static BigDecimal valorPara(Objetivo objetivo, SessaoTreino sessao, List<Serie> trabalho) {
		List<Serie> series = objetivo.getExercicio() == null ? trabalho
				: trabalho.stream().filter(serie -> serie.getExercicio().equals(objetivo.getExercicio())).toList();
		MetricaObjetivo metrica = objetivo.getMetrica();
		return switch (metrica) {
			case SESSOES_CONCLUIDAS -> BigDecimal.ONE;
			case SERIES_CONCLUIDAS -> BigDecimal.valueOf(series.size());
			case VOLUME_TOTAL -> objetivo.getExercicio() == null ? sessao.getVolumeTotalKg()
					: series.stream().map(Serie::getVolumeKg).reduce(BigDecimal.ZERO, BigDecimal::add);
			case CARGA_MAXIMA -> series.stream().map(Serie::getCargaKg).reduce(BigDecimal.ZERO, BigDecimal::max);
			case UM_RM_ESTIMADO -> series.stream().map(Serie::getUmRmEstimadoKg).reduce(BigDecimal.ZERO,
					BigDecimal::max);
		};
	}

	/** Encerra missões vencidas e garante uma missão semanal e um chefe ativos. */
	private void garantirMissoes(Personagem personagem, Instant agora) {
		List<Missao> ativas = new ArrayList<>();
		for (Missao missao : missaoRepository.findByPersonagemIdAndStatus(personagem.getId(), StatusMissao.ATIVA)) {
			if (!missao.encerrarSeVencida(agora)) {
				ativas.add(missao);
			}
		}
		if (ativas.stream().noneMatch(missao -> missao.getTipo() == TipoMissao.SEMANAL)) {
			int frequencia = personagem.getFrequenciaSemanalAlvo();
			Missao semanal = new Missao(personagem, "Semana na forja",
					"Cumpra a sua meta de %d treinos nesta semana.".formatted(frequencia), TipoMissao.SEMANAL,
					agora, agora.plus(Duration.ofDays(7)),
					recompensaRepository.findFirstByNome(RECOMPENSA_MISSAO_SEMANAL).orElse(null));
			semanal.adicionarObjetivo("Finalizar %d treinos".formatted(frequencia),
					MetricaObjetivo.SESSOES_CONCLUIDAS, null, BigDecimal.valueOf(frequencia));
			semanal.adicionarObjetivo("Completar %d séries de trabalho".formatted(frequencia * 12),
					MetricaObjetivo.SERIES_CONCLUIDAS, null, BigDecimal.valueOf(frequencia * 12L));
			missaoRepository.save(semanal);
		}
		if (ativas.stream().noneMatch(Missao::isChefe)) {
			int vida = RegrasProgressao.vidaDoChefe(personagem.getNivel());
			Missao chefe = new Missao(personagem, "Batalha contra o " + NOME_CHEFE,
					"Cada quilo levantado em séries de trabalho causa 1 ponto de dano. Derrote o chefe em 14 dias.",
					TipoMissao.CHEFE, agora, agora.plus(Duration.ofDays(14)),
					recompensaRepository.findFirstByNome(RECOMPENSA_CHEFE).orElse(null));
			chefe.definirChefe(NOME_CHEFE, vida);
			chefe.adicionarObjetivo("Causar %d de dano (kg de volume)".formatted(vida), MetricaObjetivo.VOLUME_TOTAL,
					null, BigDecimal.valueOf(vida));
			missaoRepository.save(chefe);
		}
	}

	private Instant agora() {
		return Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
	}

	/** Acumula as recompensas de um treino e registra os eventos de nível e atributo no final. */
	private final class Premiacao {

		private final Personagem personagem;
		private final SessaoTreino sessao;
		private final Instant momento;
		private final int nivelInicial;
		private final Map<TipoAtributo, Integer> niveisIniciais = new EnumMap<>(TipoAtributo.class);

		Premiacao(Personagem personagem, SessaoTreino sessao, Instant momento) {
			this.personagem = personagem;
			this.sessao = sessao;
			this.momento = momento;
			this.nivelInicial = personagem.getNivel();
			for (TipoAtributo tipo : TipoAtributo.values()) {
				niveisIniciais.put(tipo, personagem.atributo(tipo).getNivel());
			}
		}

		void experiencia(TipoEvento tipo, String regra, String descricao, int experiencia, String chave,
				Missao missao, Conquista conquista) {
			personagem.ganharExperiencia(experiencia);
			registrar(tipo, regra, descricao, experiencia, chave, missao, conquista);
		}

		void recompensa(TipoEvento tipo, String regra, String descricao, Recompensa recompensa, String chave,
				Missao missao, Conquista conquista) {
			int experiencia = recompensa == null ? 0 : recompensa.getExperiencia();
			if (recompensa != null && recompensa.getTipoAtributo() != null) {
				atributo(recompensa.getTipoAtributo(),
						recompensa.getPontosAtributo() * RegrasProgressao.PONTOS_ATRIBUTO_POR_PONTO_DE_RECOMPENSA);
			}
			experiencia(tipo, regra, descricao, experiencia, chave, missao, conquista);
		}

		void atributo(TipoAtributo tipo, int pontos) {
			personagem.atributo(tipo).ganharExperiencia(pontos);
		}

		void registrarEvolucoes() {
			for (int nivel = nivelInicial + 1; nivel <= personagem.getNivel(); nivel++) {
				registrar(TipoEvento.NIVEL_ALCANCADO, "NIVEL", "Nível %d alcançado".formatted(nivel), 0,
						"personagem-%d-nivel-%d".formatted(personagem.getId(), nivel), null, null);
			}
			for (TipoAtributo tipo : TipoAtributo.values()) {
				int atual = personagem.atributo(tipo).getNivel();
				for (int nivel = niveisIniciais.get(tipo) + 1; nivel <= atual; nivel++) {
					registrar(TipoEvento.ATRIBUTO_EVOLUIDO, "ATRIBUTO_" + tipo,
							"%s chegou ao nível %d".formatted(nomeDe(tipo), nivel), 0,
							"personagem-%d-%s-nivel-%d".formatted(personagem.getId(), tipo, nivel), null, null);
				}
			}
		}

		private void registrar(TipoEvento tipo, String regra, String descricao, int experiencia, String chave,
				Missao missao, Conquista conquista) {
			eventoRepository.save(new EventoProgressao(personagem, tipo, regra, descricao, experiencia, chave, momento)
					.originadoPor(sessao, missao, conquista));
		}
	}

	private static String nomeDe(TipoAtributo tipo) {
		return switch (tipo) {
			case FORCA -> "Força";
			case RESISTENCIA -> "Resistência";
			case VIGOR -> "Vigor";
			case DISCIPLINA -> "Disciplina";
		};
	}
}

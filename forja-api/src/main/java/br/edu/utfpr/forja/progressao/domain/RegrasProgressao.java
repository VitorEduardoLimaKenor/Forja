package br.edu.utfpr.forja.progressao.domain;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.edu.utfpr.forja.personagem.domain.TipoAtributo;
import br.edu.utfpr.forja.treino.domain.Serie;

/**
 * Regras de pontuação do RPG, sem acesso a banco (testadas em {@code RegrasProgressaoTest}).
 *
 * <ul>
 * <li>Experiência do treino: 50 de base + 1 a cada 100 kg de volume (até 200) + 5 por série de trabalho (até
 * 100).</li>
 * <li>Recorde superado: 25 de experiência cada.</li>
 * <li>Força: 10 por série de até 6 repetições, 5 por série de 7 a 11 e 15 por recorde superado.</li>
 * <li>Resistência: 10 por série de 12 ou mais repetições e 5 por série de 7 a 11.</li>
 * <li>Vigor: 1 a cada 250 kg de volume (até 80).</li>
 * <li>Disciplina: 20 por treino + 5 por treino da sequência atual (até 50).</li>
 * </ul>
 */
public final class RegrasProgressao {

	public static final int EXPERIENCIA_BASE_TREINO = 50;
	public static final int EXPERIENCIA_POR_RECORDE = 25;
	public static final int PONTOS_ATRIBUTO_POR_PONTO_DE_RECOMPENSA = 100;

	private RegrasProgressao() {
	}

	/** Resumo do treino usado nas regras. */
	public record ResumoTreino(int seriesTrabalho, BigDecimal volumeKg, List<Integer> repeticoes) {

		public static ResumoTreino de(List<Serie> series, BigDecimal volumeKg) {
			List<Serie> trabalho = series.stream().filter(Serie::isTrabalho).toList();
			return new ResumoTreino(trabalho.size(), volumeKg == null ? BigDecimal.ZERO : volumeKg,
					trabalho.stream().map(Serie::getRepeticoes).toList());
		}
	}

	public static int experienciaDoTreino(ResumoTreino resumo) {
		return EXPERIENCIA_BASE_TREINO + experienciaDoVolume(resumo) + experienciaDasSeries(resumo);
	}

	public static int experienciaDoVolume(ResumoTreino resumo) {
		return Math.min(200, resumo.volumeKg().intValue() / 100);
	}

	public static int experienciaDasSeries(ResumoTreino resumo) {
		return Math.min(100, resumo.seriesTrabalho() * 5);
	}

	/** Pontos de experiência de cada atributo ganhos no treino. */
	public static Map<TipoAtributo, Integer> pontosDeAtributo(ResumoTreino resumo, int recordesSuperados,
			int sequenciaAtual) {
		int forca = recordesSuperados * 15;
		int resistencia = 0;
		for (int repeticoes : resumo.repeticoes()) {
			if (repeticoes <= 6) {
				forca += 10;
			} else if (repeticoes < 12) {
				forca += 5;
				resistencia += 5;
			} else {
				resistencia += 10;
			}
		}
		Map<TipoAtributo, Integer> pontos = new EnumMap<>(TipoAtributo.class);
		pontos.put(TipoAtributo.FORCA, forca);
		pontos.put(TipoAtributo.RESISTENCIA, resistencia);
		pontos.put(TipoAtributo.VIGOR, Math.min(80, resumo.volumeKg().intValue() / 250));
		pontos.put(TipoAtributo.DISCIPLINA, 20 + Math.min(50, sequenciaAtual * 5));
		return pontos;
	}

	/** Vida do chefe: cresce 2.000 kg a cada nível do personagem. */
	public static int vidaDoChefe(int nivelPersonagem) {
		return 8000 + 2000 * (nivelPersonagem - 1);
	}
}

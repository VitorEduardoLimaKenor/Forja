package br.edu.utfpr.forja.progressao.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.edu.utfpr.forja.personagem.domain.Personagem;
import br.edu.utfpr.forja.personagem.domain.TipoAtributo;
import br.edu.utfpr.forja.progressao.domain.RegrasProgressao.ResumoTreino;

class RegrasProgressaoTest {

	@Test
	void experienciaDoTreinoSomaBaseVolumeESeriesComLimites() {
		assertThat(RegrasProgressao.experienciaDoTreino(new ResumoTreino(2, new BigDecimal("1100"), List.of(5, 5))))
				.isEqualTo(50 + 11 + 10);
		// Volume e séries têm teto: 200 e 100.
		assertThat(RegrasProgressao.experienciaDoTreino(new ResumoTreino(40, new BigDecimal("50000"), List.of())))
				.isEqualTo(50 + 200 + 100);
	}

	@Test
	void faixaDeRepeticoesDefineForcaOuResistencia() {
		var pontos = RegrasProgressao.pontosDeAtributo(
				new ResumoTreino(3, new BigDecimal("1000"), List.of(3, 8, 15)), 1, 2);
		assertThat(pontos.get(TipoAtributo.FORCA)).isEqualTo(15 + 10 + 5);
		assertThat(pontos.get(TipoAtributo.RESISTENCIA)).isEqualTo(5 + 10);
		assertThat(pontos.get(TipoAtributo.VIGOR)).isEqualTo(4);
		assertThat(pontos.get(TipoAtributo.DISCIPLINA)).isEqualTo(20 + 10);
	}

	@Test
	void curvaDeNiveis() {
		assertThat(Personagem.experienciaParaNivel(1)).isZero();
		assertThat(Personagem.experienciaParaNivel(2)).isEqualTo(100);
		assertThat(Personagem.experienciaParaNivel(3)).isEqualTo(300);
		assertThat(Personagem.experienciaParaNivel(5)).isEqualTo(1000);
		assertThat(RegrasProgressao.vidaDoChefe(1)).isEqualTo(8000);
		assertThat(RegrasProgressao.vidaDoChefe(3)).isEqualTo(12000);
	}
}

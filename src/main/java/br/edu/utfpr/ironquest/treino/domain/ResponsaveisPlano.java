package br.edu.utfpr.ironquest.treino.domain;

/**
 * Quem responde por um plano de treino: o dono (jogador que segue o plano) e o autor (quem o montou, opcional).
 *
 * @param usuarioId dono do plano
 * @param autorId treinador ou administrador que montou o plano; nulo quando o próprio dono o montou
 */
public record ResponsaveisPlano(Long usuarioId, Long autorId) {
}

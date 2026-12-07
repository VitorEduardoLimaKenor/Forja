package br.edu.utfpr.forja.treino.event;

import br.edu.utfpr.forja.treino.domain.SessaoTreino;

/**
 * Publicado quando uma sessão é finalizada pela primeira vez, dentro da mesma transação. O motor de progressão
 * (módulo progressao) escuta este evento, e o módulo de treino não precisa conhecer as regras do RPG.
 *
 * @param sessao sessão recém-finalizada
 * @param recordesSuperados quantos recordes anteriores foram superados (recordes criados pela primeira vez não contam)
 * @param novosRecordes total de recordes criados ou superados na sessão
 */
public record SessaoFinalizadaEvent(SessaoTreino sessao, int recordesSuperados, int novosRecordes) {
}

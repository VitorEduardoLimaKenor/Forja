import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Finalizacao, FiltroSessao, Pagina, Recorde, Serie, Sessao, SessaoResumo, TipoSerie } from '../../core/modelos';

export interface SerieForm {
  exercicioId: number;
  tipo: TipoSerie;
  repeticoes: number;
  cargaKg: number;
  rpe: number | null;
  rir: number | null;
}

/** Sessões de treino, séries e recordes (SessaoTreinoController). */
@Injectable({ providedIn: 'root' })
export class SessaoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api`;

  /** Pesquisa com filtro e paginação (aulas 15 e 16 da API). */
  pesquisar(filtro: FiltroSessao): Observable<Pagina<SessaoResumo>> {
    let params = new HttpParams().set('page', filtro.pagina).set('size', filtro.itensPorPagina);
    if (filtro.usuarioId) params = params.set('usuarioId', filtro.usuarioId);
    if (filtro.status) params = params.set('status', filtro.status);
    if (filtro.planoTreinoId) params = params.set('planoTreinoId', filtro.planoTreinoId);
    if (filtro.exercicioId) params = params.set('exercicioId', filtro.exercicioId);
    if (filtro.dataTreinoDe) params = params.set('dataTreinoDe', dataIso(filtro.dataTreinoDe));
    if (filtro.dataTreinoAte) params = params.set('dataTreinoAte', dataIso(filtro.dataTreinoAte));
    if (filtro.observacoes) params = params.set('observacoes', filtro.observacoes);
    if (filtro.ordenacao) params = params.set('sort', filtro.ordenacao);
    return this.http.get<Pagina<SessaoResumo>>(`${this.url}/sessoes-treino`, { params });
  }

  buscar(id: number): Observable<Sessao> {
    return this.http.get<Sessao>(`${this.url}/sessoes-treino/${id}`);
  }

  iniciar(usuarioId: number, planoTreinoId: number | null, observacoes: string | null): Observable<Sessao> {
    return this.http.post<Sessao>(`${this.url}/usuarios/${usuarioId}/sessoes-treino`, { planoTreinoId, observacoes });
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/sessoes-treino/${id}`);
  }

  adicionarSerie(sessaoId: number, serie: SerieForm): Observable<Serie> {
    return this.http.post<Serie>(`${this.url}/sessoes-treino/${sessaoId}/series`, serie);
  }

  atualizarSerie(sessaoId: number, serieId: number, serie: SerieForm): Observable<Serie> {
    return this.http.put<Serie>(`${this.url}/sessoes-treino/${sessaoId}/series/${serieId}`, serie);
  }

  removerSerie(sessaoId: number, serieId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/sessoes-treino/${sessaoId}/series/${serieId}`);
  }

  finalizar(id: number): Observable<Finalizacao> {
    return this.http.post<Finalizacao>(`${this.url}/sessoes-treino/${id}/finalizar`, {});
  }

  cancelar(id: number): Observable<Sessao> {
    return this.http.post<Sessao>(`${this.url}/sessoes-treino/${id}/cancelar`, {});
  }

  recordes(usuarioId: number, exercicioId?: number | null): Observable<Recorde[]> {
    let params = new HttpParams();
    if (exercicioId) params = params.set('exercicioId', exercicioId);
    return this.http.get<Recorde[]>(`${this.url}/usuarios/${usuarioId}/recordes`, { params });
  }
}

/** Date local para yyyy-MM-dd (LocalDate da API), sem converter para UTC. */
export function dataIso(data: Date): string {
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${data.getFullYear()}-${mes}-${dia}`;
}

import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  Conquista,
  ConquistaObtida,
  EventoProgressao,
  Missao,
  ObjetivoPessoal,
  Personagem,
  Recompensa,
  TipoAtributo,
} from '../../core/modelos';

/** Personagem, jornada (missões, conquistas, eventos) e catálogo de recompensas e conquistas. */
@Injectable({ providedIn: 'root' })
export class ProgressaoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api`;

  personagemDoUsuario(usuarioId: number): Observable<Personagem> {
    return this.http.get<Personagem>(`${this.url}/usuarios/${usuarioId}/personagem`);
  }

  criarPersonagem(usuarioId: number, nome: string, objetivoPrincipal: ObjetivoPessoal, frequenciaSemanalAlvo: number): Observable<Personagem> {
    return this.http.post<Personagem>(`${this.url}/usuarios/${usuarioId}/personagem`, { nome, objetivoPrincipal, frequenciaSemanalAlvo });
  }

  atualizarPersonagem(id: number, nome: string, objetivoPrincipal: ObjetivoPessoal, frequenciaSemanalAlvo: number): Observable<Personagem> {
    return this.http.put<Personagem>(`${this.url}/personagens/${id}`, { nome, objetivoPrincipal, frequenciaSemanalAlvo });
  }

  missoes(personagemId: number, status?: string): Observable<Missao[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', status);
    return this.http.get<Missao[]>(`${this.url}/personagens/${personagemId}/missoes`, { params });
  }

  conquistasObtidas(personagemId: number): Observable<ConquistaObtida[]> {
    return this.http.get<ConquistaObtida[]>(`${this.url}/personagens/${personagemId}/conquistas`);
  }

  eventos(personagemId: number): Observable<EventoProgressao[]> {
    return this.http.get<EventoProgressao[]>(`${this.url}/personagens/${personagemId}/eventos`);
  }

  listarConquistas(): Observable<Conquista[]> {
    return this.http.get<Conquista[]>(`${this.url}/conquistas`);
  }

  salvarConquista(id: number | null, conquista: { codigo: string; nome: string; descricao: string; regra: string; recompensaId: number | null }): Observable<Conquista> {
    return id
      ? this.http.put<Conquista>(`${this.url}/conquistas/${id}`, conquista)
      : this.http.post<Conquista>(`${this.url}/conquistas`, conquista);
  }

  excluirConquista(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/conquistas/${id}`);
  }

  listarRecompensas(): Observable<Recompensa[]> {
    return this.http.get<Recompensa[]>(`${this.url}/recompensas`);
  }

  salvarRecompensa(
    id: number | null,
    recompensa: { nome: string; descricao: string | null; experiencia: number; tipoAtributo: TipoAtributo | null; pontosAtributo: number },
  ): Observable<Recompensa> {
    return id
      ? this.http.put<Recompensa>(`${this.url}/recompensas/${id}`, recompensa)
      : this.http.post<Recompensa>(`${this.url}/recompensas`, recompensa);
  }

  excluirRecompensa(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/recompensas/${id}`);
  }
}

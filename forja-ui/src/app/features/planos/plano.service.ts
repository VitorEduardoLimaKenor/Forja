import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { PlanoTreino } from '../../core/modelos';

export interface PlanoForm {
  nome: string;
  descricao: string | null;
  ativo: boolean;
  autorId: number | null;
  itens: { exercicioId: number; seriesAlvo: number; repeticoesAlvo: number; descansoSegundos: number | null; observacao: string | null }[];
}

/** Planos de treino (PlanoTreinoController). */
@Injectable({ providedIn: 'root' })
export class PlanoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api`;

  listar(usuarioId: number): Observable<PlanoTreino[]> {
    return this.http.get<PlanoTreino[]>(`${this.url}/usuarios/${usuarioId}/planos-treino`);
  }

  buscar(id: number): Observable<PlanoTreino> {
    return this.http.get<PlanoTreino>(`${this.url}/planos-treino/${id}`);
  }

  criar(usuarioId: number, plano: PlanoForm): Observable<PlanoTreino> {
    return this.http.post<PlanoTreino>(`${this.url}/usuarios/${usuarioId}/planos-treino`, plano);
  }

  atualizar(id: number, plano: PlanoForm): Observable<PlanoTreino> {
    return this.http.put<PlanoTreino>(`${this.url}/planos-treino/${id}`, plano);
  }

  alterarAtivo(id: number, ativo: boolean): Observable<void> {
    return this.http.put<void>(`${this.url}/planos-treino/${id}/ativo`, ativo);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/planos-treino/${id}`);
  }
}

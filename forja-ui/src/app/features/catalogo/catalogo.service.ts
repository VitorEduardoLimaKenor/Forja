import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Equipamento, Exercicio, GrupoMuscular, TipoExercicio } from '../../core/modelos';

export interface ExercicioForm {
  nome: string;
  descricao: string | null;
  grupoMuscularId: number;
  tipo: TipoExercicio;
  equipamento: Equipamento;
}

/** Grupos musculares e exercícios (CatalogoTreinoController). */
@Injectable({ providedIn: 'root' })
export class CatalogoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api`;

  listarGrupos(): Observable<GrupoMuscular[]> {
    return this.http.get<GrupoMuscular[]>(`${this.url}/grupos-musculares`);
  }

  salvarGrupo(grupo: { id?: number; nome: string; descricao: string | null }): Observable<GrupoMuscular> {
    const corpo = { nome: grupo.nome, descricao: grupo.descricao };
    return grupo.id
      ? this.http.put<GrupoMuscular>(`${this.url}/grupos-musculares/${grupo.id}`, corpo)
      : this.http.post<GrupoMuscular>(`${this.url}/grupos-musculares`, corpo);
  }

  excluirGrupo(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/grupos-musculares/${id}`);
  }

  listarExercicios(grupoMuscularId?: number | null, ativo?: boolean | null): Observable<Exercicio[]> {
    let params = new HttpParams();
    if (grupoMuscularId) params = params.set('grupoMuscularId', grupoMuscularId);
    if (ativo !== null && ativo !== undefined) params = params.set('ativo', ativo);
    return this.http.get<Exercicio[]>(`${this.url}/exercicios`, { params });
  }

  buscarExercicio(id: number): Observable<Exercicio> {
    return this.http.get<Exercicio>(`${this.url}/exercicios/${id}`);
  }

  salvarExercicio(id: number | null, exercicio: ExercicioForm): Observable<Exercicio> {
    return id
      ? this.http.put<Exercicio>(`${this.url}/exercicios/${id}`, exercicio)
      : this.http.post<Exercicio>(`${this.url}/exercicios`, exercicio);
  }

  alterarAtivoExercicio(id: number, ativo: boolean): Observable<void> {
    return this.http.put<void>(`${this.url}/exercicios/${id}/ativo`, ativo);
  }

  excluirExercicio(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/exercicios/${id}`);
  }
}

import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { NomePapel, Papel, Usuario } from '../../core/modelos';

/** Usuários e papéis (UsuarioController). */
@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api`;

  listar(ativo?: boolean | null): Observable<Usuario[]> {
    let params = new HttpParams();
    if (ativo !== null && ativo !== undefined) params = params.set('ativo', ativo);
    return this.http.get<Usuario[]>(`${this.url}/usuarios`, { params });
  }

  buscar(id: number): Observable<Usuario> {
    return this.http.get<Usuario>(`${this.url}/usuarios/${id}`);
  }

  /** Cadastro: público para criar a própria conta de jogador; o administrador também escolhe os papéis. */
  criar(nome: string, email: string, senha: string, papeis?: NomePapel[]): Observable<Usuario> {
    return this.http.post<Usuario>(`${this.url}/usuarios`, { nome, email, senha, papeis: papeis?.length ? papeis : undefined });
  }

  atualizar(id: number, nome: string, email: string): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/usuarios/${id}`, { nome, email });
  }

  alterarAtivo(id: number, ativo: boolean): Observable<void> {
    return this.http.put<void>(`${this.url}/usuarios/${id}/ativo`, ativo);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/usuarios/${id}`);
  }

  listarPapeis(): Observable<Papel[]> {
    return this.http.get<Papel[]>(`${this.url}/papeis`);
  }
}

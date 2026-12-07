import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, firstValueFrom, map, tap } from 'rxjs';

import { environment } from '../../../environments/environment';

/** Conteúdo do access token emitido pela API (EmissorTokens). */
export interface ClaimsJwt {
  sub: string;
  usuario_id: number;
  nome: string;
  papeis: string[];
  authorities: string[];
  scope: string;
  client_id: string;
  exp: number;
}

interface RespostaToken {
  access_token: string;
  token_type: string;
  expires_in: number;
  scope: string;
}

const CHAVE_TOKEN = 'forja.token';

/**
 * Segurança do frontend (aula "Angular - Segurança"): login pelo password flow do OAuth 2, leitura do JWT,
 * renovação pelo refresh token guardado no cookie HttpOnly e logout.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly tokenUrl = `${environment.apiUrl}/oauth/token`;
  private readonly revokeUrl = `${environment.apiUrl}/tokens/revoke`;

  private readonly token = signal<string | null>(this.lerTokenSalvo());
  readonly jwtPayload = computed(() => decodificar(this.token()));
  readonly logado = computed(() => this.jwtPayload() !== null);
  readonly usuarioId = computed(() => this.jwtPayload()?.usuario_id ?? null);
  readonly nomeUsuario = computed(() => this.jwtPayload()?.nome ?? '');

  /** Promessa de renovação em andamento, compartilhada por requisições simultâneas que receberam 401. */
  private renovacao: Promise<string | null> | null = null;

  get accessToken(): string | null {
    return this.token();
  }

  login(email: string, senha: string): Observable<void> {
    const corpo = new HttpParams().set('grant_type', 'password').set('username', email).set('password', senha);
    return this.http
      .post<RespostaToken>(this.tokenUrl, corpo.toString(), { headers: this.cabecalhosCliente(), withCredentials: true })
      .pipe(
        tap((resposta) => this.armazenarToken(resposta.access_token)),
        map(() => undefined),
      );
  }

  /** Pede um novo access token. O refresh token vai sozinho no cookie (aulas 08 e 09 de segurança da API). */
  renovarAccessToken(): Promise<string | null> {
    if (!this.renovacao) {
      const corpo = new HttpParams().set('grant_type', 'refresh_token');
      this.renovacao = firstValueFrom(
        this.http.post<RespostaToken>(this.tokenUrl, corpo.toString(), {
          headers: this.cabecalhosCliente(),
          withCredentials: true,
        }),
      )
        .then((resposta) => {
          this.armazenarToken(resposta.access_token);
          return resposta.access_token;
        })
        .catch(() => {
          this.limparAccessToken();
          return null;
        })
        .finally(() => (this.renovacao = null));
    }
    return this.renovacao;
  }

  /** Logout: a API revoga os refresh tokens do usuário e apaga o cookie. */
  logout(): Observable<void> {
    return this.http.delete<void>(this.revokeUrl, { withCredentials: true }).pipe(tap(() => this.limparAccessToken()));
  }

  limparAccessToken(): void {
    localStorage.removeItem(CHAVE_TOKEN);
    this.token.set(null);
  }

  isAccessTokenInvalido(): boolean {
    const payload = this.jwtPayload();
    return !payload || payload.exp * 1000 <= Date.now();
  }

  temPermissao(permissao: string): boolean {
    return this.jwtPayload()?.authorities.includes(permissao) ?? false;
  }

  temQualquerPermissao(permissoes: string[]): boolean {
    return permissoes.some((permissao) => this.temPermissao(permissao));
  }

  ehAdministrador(): boolean {
    return this.jwtPayload()?.papeis.includes('ADMINISTRADOR') ?? false;
  }

  private armazenarToken(token: string): void {
    localStorage.setItem(CHAVE_TOKEN, token);
    this.token.set(token);
  }

  private lerTokenSalvo(): string | null {
    try {
      return localStorage.getItem(CHAVE_TOKEN);
    } catch {
      return null;
    }
  }

  private cabecalhosCliente(): HttpHeaders {
    return new HttpHeaders({
      'Content-Type': 'application/x-www-form-urlencoded',
      Authorization: 'Basic ' + btoa(`${environment.oauthCliente}:${environment.oauthSegredo}`),
    });
  }
}

/** Lê o payload do JWT (base64url). A assinatura é conferida pela API, não pelo navegador. */
function decodificar(token: string | null): ClaimsJwt | null {
  if (!token) {
    return null;
  }
  try {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(
      atob(base64)
        .split('')
        .map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0'))
        .join(''),
    );
    return JSON.parse(json) as ClaimsJwt;
  } catch {
    return null;
  }
}

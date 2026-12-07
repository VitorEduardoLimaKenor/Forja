import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, from, switchMap, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';
import { AuthService } from './auth.service';

/**
 * Envia o access token em toda chamada a /api. Se o token venceu, renova antes pelo refresh token (cookie) e,
 * se a renovação falhar, leva o usuário de volta ao login.
 */
export const authInterceptor: HttpInterceptorFn = (requisicao, proximo) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const chamaApi = requisicao.url.startsWith(`${environment.apiUrl}/api`) || requisicao.url.includes('/tokens/revoke');
  const cadastroPublico = requisicao.method === 'POST' && requisicao.url === `${environment.apiUrl}/api/usuarios` && !auth.logado();
  if (!chamaApi || cadastroPublico) {
    return proximo(requisicao);
  }

  const comToken = (token: string | null) =>
    token ? requisicao.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : requisicao;

  const tokenAtual = auth.isAccessTokenInvalido() ? from(auth.renovarAccessToken()) : from(Promise.resolve(auth.accessToken));

  return tokenAtual.pipe(
    switchMap((token) => {
      if (!token) {
        router.navigate(['/login']);
        return throwError(() => new HttpErrorResponse({ status: 401, statusText: 'Sessão expirada' }));
      }
      return proximo(comToken(token));
    }),
    catchError((erro: unknown) => {
      // Token revogado (logout em outro dispositivo) ou expirado no meio do caminho: tenta renovar uma vez.
      if (erro instanceof HttpErrorResponse && erro.status === 401 && !requisicao.url.includes('/tokens/revoke')) {
        return from(auth.renovarAccessToken()).pipe(
          switchMap((novo) => {
            if (!novo) {
              router.navigate(['/login']);
              return throwError(() => erro);
            }
            return proximo(comToken(novo));
          }),
        );
      }
      return throwError(() => erro);
    }),
  );
};

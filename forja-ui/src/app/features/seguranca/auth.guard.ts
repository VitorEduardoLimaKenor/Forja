import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

/**
 * Protege as rotas: exige login e, quando a rota define {@code data: { permissoes: [...] }}, pelo menos uma
 * das permissões (authorities do JWT).
 */
export const authGuard: CanActivateFn = async (rota) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.isAccessTokenInvalido()) {
    const token = await auth.renovarAccessToken();
    if (!token) {
      return router.createUrlTree(['/login']);
    }
  }

  const permissoes = rota.data?.['permissoes'] as string[] | undefined;
  if (permissoes && !auth.temQualquerPermissao(permissoes)) {
    return router.createUrlTree(['/nao-autorizado']);
  }
  return true;
};

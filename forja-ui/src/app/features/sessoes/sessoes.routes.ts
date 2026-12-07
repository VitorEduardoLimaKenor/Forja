import { Routes } from '@angular/router';

import { authGuard } from '../seguranca/auth.guard';

export default [
  { path: '', loadComponent: () => import('./sessoes-pesquisa') },
  {
    path: 'nova',
    canActivate: [authGuard],
    data: { permissoes: ['ROLE_REGISTRAR_TREINO'] },
    loadComponent: () => import('./sessao-treino'),
  },
  { path: ':id', loadComponent: () => import('./sessao-treino') },
] satisfies Routes;

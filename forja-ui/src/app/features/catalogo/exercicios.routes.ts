import { Routes } from '@angular/router';

import { authGuard } from '../seguranca/auth.guard';

export default [
  { path: '', loadComponent: () => import('./exercicios-pesquisa') },
  {
    path: 'novo',
    canActivate: [authGuard],
    data: { permissoes: ['ROLE_CADASTRAR_CATALOGO'] },
    loadComponent: () => import('./exercicio-cadastro'),
  },
  {
    path: ':id',
    canActivate: [authGuard],
    data: { permissoes: ['ROLE_CADASTRAR_CATALOGO'] },
    loadComponent: () => import('./exercicio-cadastro'),
  },
] satisfies Routes;

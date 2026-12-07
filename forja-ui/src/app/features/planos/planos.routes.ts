import { Routes } from '@angular/router';

import { authGuard } from '../seguranca/auth.guard';

export default [
  { path: '', loadComponent: () => import('./planos-pesquisa') },
  { path: 'novo', canActivate: [authGuard], data: { permissoes: ['ROLE_CADASTRAR_PLANO'] }, loadComponent: () => import('./plano-cadastro') },
  { path: ':id', canActivate: [authGuard], data: { permissoes: ['ROLE_CADASTRAR_PLANO'] }, loadComponent: () => import('./plano-cadastro') },
] satisfies Routes;

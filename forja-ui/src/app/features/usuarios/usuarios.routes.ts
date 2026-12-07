import { Routes } from '@angular/router';

import { authGuard } from '../seguranca/auth.guard';

export default [
  { path: '', loadComponent: () => import('./usuarios-pesquisa') },
  { path: 'novo', canActivate: [authGuard], data: { permissoes: ['ROLE_CADASTRAR_USUARIO'] }, loadComponent: () => import('./usuario-cadastro') },
  { path: ':id', canActivate: [authGuard], data: { permissoes: ['ROLE_CADASTRAR_USUARIO'] }, loadComponent: () => import('./usuario-cadastro') },
] satisfies Routes;

import { Routes } from '@angular/router';

import { authGuard } from './features/seguranca/auth.guard';
import { Shell } from './layout/shell';

/**
 * Rotas da aplicação (aulas "Roteamento e Navegação"). Cada funcionalidade é carregada sob demanda
 * (lazy loading), no papel que os módulos de funcionalidade tinham nas aulas de "Módulos".
 */
export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./features/seguranca/login') },
  { path: 'cadastro', loadComponent: () => import('./features/seguranca/cadastro-conta') },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'painel' },
      { path: 'painel', loadComponent: () => import('./features/painel/painel') },
      {
        path: 'sessoes',
        canActivate: [authGuard],
        data: { permissoes: ['ROLE_PESQUISAR_TREINO'] },
        loadChildren: () => import('./features/sessoes/sessoes.routes'),
      },
      {
        path: 'recordes',
        canActivate: [authGuard],
        data: { permissoes: ['ROLE_PESQUISAR_TREINO'] },
        loadComponent: () => import('./features/recordes/recordes'),
      },
      {
        path: 'planos',
        canActivate: [authGuard],
        data: { permissoes: ['ROLE_PESQUISAR_PLANO'] },
        loadChildren: () => import('./features/planos/planos.routes'),
      },
      {
        path: 'exercicios',
        canActivate: [authGuard],
        data: { permissoes: ['ROLE_PESQUISAR_CATALOGO'] },
        loadChildren: () => import('./features/catalogo/exercicios.routes'),
      },
      {
        path: 'grupos-musculares',
        canActivate: [authGuard],
        data: { permissoes: ['ROLE_PESQUISAR_CATALOGO'] },
        loadComponent: () => import('./features/catalogo/grupos-musculares'),
      },
      {
        path: 'conquistas',
        canActivate: [authGuard],
        data: { permissoes: ['ROLE_PESQUISAR_CATALOGO'] },
        loadComponent: () => import('./features/progressao/catalogo-progressao'),
      },
      {
        path: 'usuarios',
        canActivate: [authGuard],
        data: { permissoes: ['ROLE_PESQUISAR_USUARIO'] },
        loadChildren: () => import('./features/usuarios/usuarios.routes'),
      },
      { path: 'nao-autorizado', loadComponent: () => import('./layout/nao-autorizado') },
    ],
  },
  { path: '**', loadComponent: () => import('./layout/pagina-nao-encontrada') },
];

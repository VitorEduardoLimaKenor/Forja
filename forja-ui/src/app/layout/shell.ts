import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../core/error-handler.service';
import { AuthService } from '../features/seguranca/auth.service';

interface ItemMenu {
  rotulo: string;
  icone: string;
  rota: string;
  permissoes?: string[];
}

/**
 * Estrutura das telas autenticadas: barra de navegação (aula 06) e menu lateral que abre e fecha
 * (aula 07: menu intercambiável). Os itens aparecem conforme as permissões do usuário no JWT.
 */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ButtonModule, TooltipModule],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly menuAberto = signal(window.innerWidth > 900);

  private readonly itens: ItemMenu[] = [
    { rotulo: 'Minha forja', icone: 'pi pi-home', rota: '/painel' },
    { rotulo: 'Treinos', icone: 'pi pi-bolt', rota: '/sessoes', permissoes: ['ROLE_PESQUISAR_TREINO'] },
    { rotulo: 'Recordes', icone: 'pi pi-trophy', rota: '/recordes', permissoes: ['ROLE_PESQUISAR_TREINO'] },
    { rotulo: 'Planos de treino', icone: 'pi pi-list-check', rota: '/planos', permissoes: ['ROLE_PESQUISAR_PLANO'] },
    { rotulo: 'Exercícios', icone: 'pi pi-book', rota: '/exercicios', permissoes: ['ROLE_PESQUISAR_CATALOGO'] },
    { rotulo: 'Grupos musculares', icone: 'pi pi-sitemap', rota: '/grupos-musculares', permissoes: ['ROLE_PESQUISAR_CATALOGO'] },
    { rotulo: 'Conquistas e recompensas', icone: 'pi pi-star', rota: '/conquistas', permissoes: ['ROLE_PESQUISAR_CATALOGO'] },
    { rotulo: 'Usuários', icone: 'pi pi-users', rota: '/usuarios', permissoes: ['ROLE_PESQUISAR_USUARIO'] },
  ];

  protected readonly menu = computed(() => {
    this.auth.jwtPayload();
    return this.itens.filter((item) => !item.permissoes || this.auth.temQualquerPermissao(item.permissoes));
  });

  protected readonly papel = computed(() => {
    const papeis = this.auth.jwtPayload()?.papeis ?? [];
    if (papeis.includes('ADMINISTRADOR')) return 'Administrador';
    if (papeis.includes('TREINADOR')) return 'Treinador';
    return 'Jogador';
  });

  alternarMenu(): void {
    this.menuAberto.update((aberto) => !aberto);
  }

  fecharMenuNoCelular(): void {
    if (window.innerWidth <= 900) {
      this.menuAberto.set(false);
    }
  }

  sair(): void {
    this.auth.logout().subscribe({
      next: () => this.router.navigate(['/login']),
      error: (erro) => {
        this.auth.limparAccessToken();
        this.erros.handle(erro);
        this.router.navigate(['/login']);
      },
    });
  }
}

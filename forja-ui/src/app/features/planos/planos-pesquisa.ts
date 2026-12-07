import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { SelectModule } from 'primeng/select';
import { TagModule } from 'primeng/tag';
import { ToggleSwitchModule } from 'primeng/toggleswitch';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { PlanoTreino, Usuario } from '../../core/modelos';
import { ARTE_VAZIO } from '../../shared/arte';
import { AuthService } from '../seguranca/auth.service';
import { UsuarioService } from '../usuarios/usuario.service';
import { PlanoService } from './plano.service';

@Component({
  selector: 'app-planos-pesquisa',
  imports: [FormsModule, RouterLink, ButtonModule, SelectModule, TagModule, ToggleSwitchModule, TooltipModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina">
        <div>
          <h1>Planos de treino</h1>
          <p>Fichas com exercícios, séries e repetições alvo.</p>
        </div>
        <div class="acoes">
          @if (acompanhaJogadores()) {
            <p-select [(ngModel)]="usuarioId" [options]="usuarios()" optionLabel="nome" optionValue="id" [filter]="true" (onChange)="carregar()" placeholder="Jogador" />
          }
          @if (podeCadastrar()) {
            <p-button label="Novo plano" icon="pi pi-plus" (onClick)="novo()" />
          }
        </div>
      </div>
      <div class="grade grade-3">
        @for (plano of planos(); track plano.id) {
          <article class="painel plano" [class.inativo]="!plano.ativo">
            <div class="acoes">
              <h2>{{ plano.nome }}</h2>
              <span class="espaco"></span>
              @if (podeCadastrar()) {
                <p-toggleswitch [ngModel]="plano.ativo" (ngModelChange)="alterarAtivo(plano, $event)" pTooltip="Ativo" />
              }
            </div>
            @if (plano.descricao) { <p class="texto-suave">{{ plano.descricao }}</p> }
            @if (plano.autor && plano.autor.id !== plano.usuario.id) {
              <p-tag severity="info" icon="pi pi-user" [value]="'Montado por ' + plano.autor.nome" />
            }
            <ol>
              @for (item of plano.itens; track item.id) {
                <li>{{ item.exercicio?.nome }} <span class="texto-suave">{{ item.seriesAlvo }}×{{ item.repeticoesAlvo }}</span></li>
              }
            </ol>
            @if (podeCadastrar()) {
              <div class="acoes acoes-fim">
                <p-button icon="pi pi-pencil" label="Editar" [text]="true" [routerLink]="['/planos', plano.id]" />
                @if (podeRemover()) {
                  <p-button icon="pi pi-trash" [text]="true" severity="danger" (onClick)="excluir(plano)" />
                }
              </div>
            }
          </article>
        } @empty {
          <div class="painel vazio" style="grid-column: 1 / -1"><img [src]="arteVazio" alt="" />Nenhum plano cadastrado.</div>
        }
      </div>
    </div>
  `,
  styles: `
    .plano h2 { margin: 0; }
    .plano.inativo { opacity: 0.55; }
    .plano ol { padding-left: 1.2rem; display: flex; flex-direction: column; gap: 0.3rem; }
    .espaco { flex: 1; }
  `,
})
export default class PlanosPesquisa implements OnInit {
  private readonly planoService = inject(PlanoService);
  private readonly usuarioService = inject(UsuarioService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly arteVazio = ARTE_VAZIO;
  protected readonly acompanhaJogadores = computed(() => this.auth.temPermissao('ROLE_ACOMPANHAR_JOGADORES'));
  protected readonly podeCadastrar = computed(() => this.auth.temPermissao('ROLE_CADASTRAR_PLANO'));
  protected readonly podeRemover = computed(() => this.auth.temPermissao('ROLE_REMOVER_PLANO'));
  protected readonly planos = signal<PlanoTreino[]>([]);
  protected readonly usuarios = signal<Usuario[]>([]);
  protected usuarioId: number | null = null;

  ngOnInit(): void {
    this.usuarioId = this.auth.usuarioId();
    if (this.acompanhaJogadores()) {
      this.usuarioService.listar(true).subscribe({ next: (lista) => this.usuarios.set(lista), error: (e) => this.erros.handle(e) });
    }
    this.carregar();
  }

  carregar(): void {
    this.planoService.listar(this.usuarioId!).subscribe({ next: (lista) => this.planos.set(lista), error: (e) => this.erros.handle(e) });
  }

  novo(): void {
    this.router.navigate(['/planos/novo'], { queryParams: { usuarioId: this.usuarioId } });
  }

  alterarAtivo(plano: PlanoTreino, ativo: boolean): void {
    this.planoService.alterarAtivo(plano.id, ativo).subscribe({
      next: () => (plano.ativo = ativo),
      error: (erro) => this.erros.handle(erro),
    });
  }

  excluir(plano: PlanoTreino): void {
    this.confirmacao.confirm({
      header: 'Excluir plano',
      message: `Excluir o plano "${plano.nome}"?`,
      icon: 'pi pi-trash',
      acceptButtonProps: { label: 'Excluir', severity: 'danger' },
      rejectButtonProps: { label: 'Cancelar', severity: 'secondary', outlined: true },
      accept: () =>
        this.planoService.excluir(plano.id).subscribe({
          next: () => {
            this.erros.sucesso('Plano excluído.');
            this.carregar();
          },
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }
}

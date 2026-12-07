import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { ToggleSwitchModule } from 'primeng/toggleswitch';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { Usuario } from '../../core/modelos';
import { PAPEIS } from '../../shared/rotulos';
import { AuthService } from '../seguranca/auth.service';
import { UsuarioService } from './usuario.service';

@Component({
  selector: 'app-usuarios-pesquisa',
  imports: [FormsModule, RouterLink, DatePipe, ButtonModule, SelectModule, TableModule, TagModule, ToggleSwitchModule, TooltipModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina">
        <div>
          <h1>Usuários</h1>
          <p>Contas, papéis e situação.</p>
        </div>
        <div class="acoes">
          <p-select [(ngModel)]="ativo" [options]="situacoes" [showClear]="true" placeholder="Todos" (onChange)="carregar()" />
          @if (podeCadastrar()) {
            <p-button label="Novo usuário" icon="pi pi-user-plus" routerLink="/usuarios/novo" />
          }
        </div>
      </div>
      <p-table class="painel tabela" [value]="usuarios()" [paginator]="true" [rows]="10" [loading]="carregando()" [globalFilterFields]="['nome', 'email']" #tabela>
        <ng-template #header>
          <tr>
            <th pSortableColumn="nome">Nome <p-sortIcon field="nome" /></th>
            <th pSortableColumn="email">E-mail <p-sortIcon field="email" /></th>
            <th>Papéis</th>
            <th pSortableColumn="criadoEm">Desde <p-sortIcon field="criadoEm" /></th>
            <th>Ativo</th>
            @if (podeCadastrar()) { <th style="width: 7rem"></th> }
          </tr>
        </ng-template>
        <ng-template #body let-usuario>
          <tr>
            <td>{{ usuario.nome }}</td>
            <td>{{ usuario.email }}</td>
            <td>
              <div class="acoes">
                @for (papel of usuario.papeis; track papel) {
                  <p-tag [value]="papeis[papel]" [severity]="papel === 'ADMINISTRADOR' ? 'danger' : papel === 'TREINADOR' ? 'info' : 'success'" />
                }
              </div>
            </td>
            <td>{{ usuario.criadoEm | date: 'dd/MM/yyyy' }}</td>
            <td>
              @if (podeCadastrar() && usuario.id !== meuId()) {
                <p-toggleswitch [ngModel]="usuario.ativo" (ngModelChange)="alterarAtivo(usuario, $event)" />
              } @else {
                <p-tag [value]="usuario.ativo ? 'Ativo' : 'Inativo'" [severity]="usuario.ativo ? 'success' : 'secondary'" />
              }
            </td>
            @if (podeCadastrar()) {
              <td>
                <div class="acoes">
                  <p-button icon="pi pi-pencil" [rounded]="true" [text]="true" pTooltip="Editar" [routerLink]="['/usuarios', usuario.id]" />
                  @if (podeRemover() && usuario.id !== meuId()) {
                    <p-button icon="pi pi-trash" [rounded]="true" [text]="true" severity="danger" pTooltip="Excluir" (onClick)="excluir(usuario)" />
                  }
                </div>
              </td>
            }
          </tr>
        </ng-template>
      </p-table>
    </div>
  `,
})
export default class UsuariosPesquisa implements OnInit {
  private readonly usuarioService = inject(UsuarioService);
  private readonly auth = inject(AuthService);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly papeis = PAPEIS;
  protected readonly situacoes = [{ label: 'Ativos', value: true }, { label: 'Inativos', value: false }];
  protected readonly podeCadastrar = computed(() => this.auth.temPermissao('ROLE_CADASTRAR_USUARIO'));
  protected readonly podeRemover = computed(() => this.auth.temPermissao('ROLE_REMOVER_USUARIO'));
  protected readonly meuId = this.auth.usuarioId;
  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly carregando = signal(false);
  protected ativo: boolean | null = null;

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.usuarioService.listar(this.ativo).subscribe({
      next: (lista) => {
        this.usuarios.set(lista);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  alterarAtivo(usuario: Usuario, ativo: boolean): void {
    this.usuarioService.alterarAtivo(usuario.id, ativo).subscribe({
      next: () => {
        usuario.ativo = ativo;
        this.erros.sucesso(`${usuario.nome} ${ativo ? 'ativado' : 'desativado'}.`);
      },
      error: (erro) => this.erros.handle(erro),
    });
  }

  excluir(usuario: Usuario): void {
    this.confirmacao.confirm({
      header: 'Excluir usuário',
      message: `Excluir a conta de ${usuario.nome}? Personagem, treinos e progressão também serão apagados.`,
      icon: 'pi pi-exclamation-triangle',
      acceptButtonProps: { label: 'Excluir', severity: 'danger' },
      rejectButtonProps: { label: 'Cancelar', severity: 'secondary', outlined: true },
      accept: () =>
        this.usuarioService.excluir(usuario.id).subscribe({
          next: () => {
            this.erros.sucesso('Usuário excluído.');
            this.carregar();
          },
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }
}

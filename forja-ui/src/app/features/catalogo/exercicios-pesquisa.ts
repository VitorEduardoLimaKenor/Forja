import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { ToggleSwitchModule } from 'primeng/toggleswitch';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { Exercicio, GrupoMuscular } from '../../core/modelos';
import { ARTE_VAZIO } from '../../shared/arte';
import { EQUIPAMENTOS, TIPOS_EXERCICIO } from '../../shared/rotulos';
import { AuthService } from '../seguranca/auth.service';
import { CatalogoService } from './catalogo.service';

@Component({
  selector: 'app-exercicios-pesquisa',
  imports: [FormsModule, RouterLink, ButtonModule, InputTextModule, SelectModule, TableModule, TagModule, ToggleSwitchModule, TooltipModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina">
        <div>
          <h1>Exercícios</h1>
          <p>Catálogo usado nos planos e nas séries.</p>
        </div>
        @if (podeCadastrar()) {
          <p-button label="Novo exercício" icon="pi pi-plus" routerLink="/exercicios/novo" />
        }
      </div>
      <form class="painel formulario" (ngSubmit)="pesquisar()">
        <div class="campo col-4">
          <label for="grupo">Grupo muscular</label>
          <p-select inputId="grupo" name="grupo" [(ngModel)]="grupoId" [options]="grupos()" optionLabel="nome" optionValue="id"
            [showClear]="true" placeholder="Todos" />
        </div>
        <div class="campo col-4">
          <label for="situacao">Situação</label>
          <p-select inputId="situacao" name="situacao" [(ngModel)]="ativo" [options]="situacoes" [showClear]="true" placeholder="Todos" />
        </div>
        <div class="campo col-4">
          <label for="nome">Nome contém</label>
          <input pInputText id="nome" name="nome" [(ngModel)]="nome" />
        </div>
        <div class="campo acoes acoes-fim">
          <p-button type="submit" label="Pesquisar" icon="pi pi-search" />
        </div>
      </form>
      <p-table class="painel tabela" [value]="filtrados()" [paginator]="true" [rows]="10" [loading]="carregando()">
        <ng-template #header>
          <tr>
            <th pSortableColumn="nome">Nome <p-sortIcon field="nome" /></th>
            <th pSortableColumn="grupoMuscular.nome">Grupo <p-sortIcon field="grupoMuscular.nome" /></th>
            <th>Tipo</th>
            <th>Equipamento</th>
            <th>Ativo</th>
            @if (podeCadastrar()) { <th style="width: 7rem"></th> }
          </tr>
        </ng-template>
        <ng-template #body let-exercicio>
          <tr>
            <td>{{ exercicio.nome }}</td>
            <td>{{ exercicio.grupoMuscular.nome }}</td>
            <td><p-tag [value]="tipos[exercicio.tipo]" severity="secondary" /></td>
            <td>{{ equipamentos[exercicio.equipamento] }}</td>
            <td>
              @if (podeCadastrar()) {
                <p-toggleswitch [ngModel]="exercicio.ativo" (ngModelChange)="alterarAtivo(exercicio, $event)" />
              } @else {
                <p-tag [value]="exercicio.ativo ? 'Ativo' : 'Inativo'" [severity]="exercicio.ativo ? 'success' : 'secondary'" />
              }
            </td>
            @if (podeCadastrar()) {
              <td>
                <div class="acoes">
                  <p-button icon="pi pi-pencil" [rounded]="true" [text]="true" pTooltip="Editar" [routerLink]="['/exercicios', exercicio.id]" />
                  @if (podeRemover()) {
                    <p-button icon="pi pi-trash" [rounded]="true" [text]="true" severity="danger" pTooltip="Excluir" (onClick)="excluir(exercicio)" />
                  }
                </div>
              </td>
            }
          </tr>
        </ng-template>
        <ng-template #emptymessage>
          <tr><td colspan="6" class="vazio"><img [src]="arteVazio" alt="" />Nenhum exercício encontrado.</td></tr>
        </ng-template>
      </p-table>
    </div>
  `,
})
export default class ExerciciosPesquisa implements OnInit {
  private readonly catalogo = inject(CatalogoService);
  private readonly auth = inject(AuthService);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly tipos = TIPOS_EXERCICIO;
  protected readonly equipamentos = EQUIPAMENTOS;
  protected readonly arteVazio = ARTE_VAZIO;
  protected readonly situacoes = [{ label: 'Ativos', value: true }, { label: 'Inativos', value: false }];
  protected readonly podeCadastrar = computed(() => this.auth.temPermissao('ROLE_CADASTRAR_CATALOGO'));
  protected readonly podeRemover = computed(() => this.auth.temPermissao('ROLE_REMOVER_CATALOGO'));
  protected readonly exercicios = signal<Exercicio[]>([]);
  protected readonly grupos = signal<GrupoMuscular[]>([]);
  protected readonly carregando = signal(false);
  protected readonly termo = signal('');
  protected readonly filtrados = computed(() => {
    const termo = this.termo().trim().toLowerCase();
    return termo ? this.exercicios().filter((e) => e.nome.toLowerCase().includes(termo)) : this.exercicios();
  });
  protected grupoId: number | null = null;
  protected ativo: boolean | null = null;
  protected nome = '';

  ngOnInit(): void {
    this.catalogo.listarGrupos().subscribe({ next: (lista) => this.grupos.set(lista), error: (e) => this.erros.handle(e) });
    this.pesquisar();
  }

  pesquisar(): void {
    this.carregando.set(true);
    this.termo.set(this.nome);
    this.catalogo.listarExercicios(this.grupoId, this.ativo).subscribe({
      next: (lista) => {
        this.exercicios.set(lista);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  alterarAtivo(exercicio: Exercicio, ativo: boolean): void {
    this.catalogo.alterarAtivoExercicio(exercicio.id, ativo).subscribe({
      next: () => {
        exercicio.ativo = ativo;
        this.erros.sucesso(`${exercicio.nome} ${ativo ? 'ativado' : 'desativado'}.`);
      },
      error: (erro) => this.erros.handle(erro),
    });
  }

  excluir(exercicio: Exercicio): void {
    this.confirmacao.confirm({
      header: 'Excluir exercício',
      message: `Excluir "${exercicio.nome}"? Exercícios já usados em planos ou séries não podem ser excluídos; desative-os.`,
      icon: 'pi pi-trash',
      acceptButtonProps: { label: 'Excluir', severity: 'danger' },
      rejectButtonProps: { label: 'Cancelar', severity: 'secondary', outlined: true },
      accept: () =>
        this.catalogo.excluirExercicio(exercicio.id).subscribe({
          next: () => {
            this.erros.sucesso('Exercício excluído.');
            this.pesquisar();
          },
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }
}

import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { TableModule } from 'primeng/table';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { GrupoMuscular } from '../../core/modelos';
import { AuthService } from '../seguranca/auth.service';
import { CatalogoService } from './catalogo.service';

/** Grupos musculares: listagem com cadastro e edição em diálogo. */
@Component({
  selector: 'app-grupos-musculares',
  imports: [ReactiveFormsModule, ButtonModule, DialogModule, InputTextModule, TableModule, TooltipModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina">
        <div>
          <h1>Grupos musculares</h1>
          <p>Agrupam os exercícios do catálogo.</p>
        </div>
        @if (podeCadastrar()) {
          <p-button label="Novo grupo" icon="pi pi-plus" (onClick)="abrir(null)" />
        }
      </div>
      <p-table class="painel tabela" [value]="grupos()" [loading]="carregando()">
        <ng-template #header>
          <tr><th>Nome</th><th>Descrição</th>@if (podeCadastrar()) { <th style="width: 7rem"></th> }</tr>
        </ng-template>
        <ng-template #body let-grupo>
          <tr>
            <td><strong>{{ grupo.nome }}</strong></td>
            <td class="texto-suave">{{ grupo.descricao }}</td>
            @if (podeCadastrar()) {
              <td>
                <div class="acoes">
                  <p-button icon="pi pi-pencil" [rounded]="true" [text]="true" pTooltip="Editar" (onClick)="abrir(grupo)" />
                  @if (podeRemover()) {
                    <p-button icon="pi pi-trash" [rounded]="true" [text]="true" severity="danger" pTooltip="Excluir" (onClick)="excluir(grupo)" />
                  }
                </div>
              </td>
            }
          </tr>
        </ng-template>
      </p-table>
    </div>

    <p-dialog [header]="emEdicao() ? 'Editar grupo' : 'Novo grupo'" [visible]="dialogo()" (visibleChange)="dialogo.set($event)" [modal]="true" [style]="{ width: '30rem' }">
      <form [formGroup]="form" (ngSubmit)="salvar()" class="formulario">
        <div class="campo">
          <label for="nome">Nome</label>
          <input pInputText id="nome" formControlName="nome" maxlength="50" />
          @if (form.controls.nome.touched && form.controls.nome.invalid) { <small class="erro">Informe o nome (até 50 caracteres).</small> }
        </div>
        <div class="campo">
          <label for="descricao">Descrição</label>
          <input pInputText id="descricao" formControlName="descricao" maxlength="255" />
        </div>
        <div class="campo acoes acoes-fim">
          <p-button label="Cancelar" severity="secondary" (onClick)="dialogo.set(false)" />
          <p-button type="submit" label="Salvar" icon="pi pi-check" />
        </div>
      </form>
    </p-dialog>
  `,
})
export default class GruposMusculares implements OnInit {
  private readonly catalogo = inject(CatalogoService);
  private readonly auth = inject(AuthService);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly podeCadastrar = computed(() => this.auth.temPermissao('ROLE_CADASTRAR_CATALOGO'));
  protected readonly podeRemover = computed(() => this.auth.temPermissao('ROLE_REMOVER_CATALOGO'));
  protected readonly grupos = signal<GrupoMuscular[]>([]);
  protected readonly carregando = signal(false);
  protected readonly dialogo = signal(false);
  protected readonly emEdicao = signal<GrupoMuscular | null>(null);
  protected readonly form = inject(FormBuilder).group({
    nome: ['', [Validators.required, Validators.maxLength(50)]],
    descricao: ['' as string | null, Validators.maxLength(255)],
  });

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.catalogo.listarGrupos().subscribe({
      next: (lista) => {
        this.grupos.set(lista);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  abrir(grupo: GrupoMuscular | null): void {
    this.emEdicao.set(grupo);
    this.form.reset({ nome: grupo?.nome ?? '', descricao: grupo?.descricao ?? '' });
    this.dialogo.set(true);
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { nome, descricao } = this.form.getRawValue();
    this.catalogo.salvarGrupo({ id: this.emEdicao()?.id, nome: nome!.trim(), descricao: descricao || null }).subscribe({
      next: () => {
        this.dialogo.set(false);
        this.erros.sucesso('Grupo salvo.');
        this.carregar();
      },
      error: (erro) => this.erros.handle(erro),
    });
  }

  excluir(grupo: GrupoMuscular): void {
    this.confirmacao.confirm({
      header: 'Excluir grupo',
      message: `Excluir "${grupo.nome}"? Grupos com exercícios não podem ser excluídos.`,
      icon: 'pi pi-trash',
      acceptButtonProps: { label: 'Excluir', severity: 'danger' },
      rejectButtonProps: { label: 'Cancelar', severity: 'secondary', outlined: true },
      accept: () =>
        this.catalogo.excluirGrupo(grupo.id).subscribe({
          next: () => {
            this.erros.sucesso('Grupo excluído.');
            this.carregar();
          },
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }
}

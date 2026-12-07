import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TextareaModule } from 'primeng/textarea';
import { ToggleSwitchModule } from 'primeng/toggleswitch';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { Exercicio, ItemPlano } from '../../core/modelos';
import { CatalogoService } from '../catalogo/catalogo.service';
import { AuthService } from '../seguranca/auth.service';
import { PlanoService } from './plano.service';

/** Cadastro de plano com lista dinâmica de exercícios (FormArray). */
@Component({
  selector: 'app-plano-cadastro',
  imports: [ReactiveFormsModule, RouterLink, ButtonModule, InputNumberModule, InputTextModule, SelectModule, TextareaModule, ToggleSwitchModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina"><h1>{{ id() ? 'Editar plano' : 'Novo plano' }}</h1></div>
      <form class="painel formulario" [formGroup]="form" (ngSubmit)="salvar()">
        <div class="campo col-8">
          <label for="nome">Nome</label>
          <input pInputText id="nome" formControlName="nome" maxlength="100" placeholder="Ex.: Treino A - Empurrar" />
          @if (form.controls.nome.touched && form.controls.nome.invalid) { <small class="erro">Informe o nome.</small> }
        </div>
        <div class="campo col-4">
          <label for="ativo">Ativo</label>
          <p-toggleswitch inputId="ativo" formControlName="ativo" />
        </div>
        <div class="campo">
          <label for="descricao">Descrição</label>
          <textarea pTextarea id="descricao" formControlName="descricao" rows="2" maxlength="500"></textarea>
        </div>
        <h2 class="campo">Exercícios</h2>
        <div class="campo itens" formArrayName="itens">
          @for (item of itens.controls; track item; let i = $index) {
            <div class="item formulario" [formGroupName]="i">
              <div class="campo col-4">
                <label>Exercício {{ i + 1 }}</label>
                <p-select formControlName="exercicioId" [options]="exercicios()" optionLabel="nome" optionValue="id" [filter]="true" placeholder="Escolha" appendTo="body" />
              </div>
              <div class="campo col-2">
                <label>Séries</label>
                <p-inputnumber formControlName="seriesAlvo" [min]="1" [max]="20" />
              </div>
              <div class="campo col-2">
                <label>Repetições</label>
                <p-inputnumber formControlName="repeticoesAlvo" [min]="1" [max]="100" />
              </div>
              <div class="campo col-2">
                <label>Descanso (s)</label>
                <p-inputnumber formControlName="descansoSegundos" [min]="0" [max]="900" />
              </div>
              <div class="campo col-2 remover">
                <p-button icon="pi pi-trash" severity="danger" [text]="true" (onClick)="removerItem(i)" [disabled]="itens.length === 1" ariaLabel="Remover exercício" />
              </div>
            </div>
          }
          @if (itens.touched && itens.invalid) { <small class="erro">Preencha exercício, séries e repetições de cada item.</small> }
          <p-button label="Adicionar exercício" icon="pi pi-plus" [outlined]="true" (onClick)="adicionarItem()" [disabled]="itens.length >= 30" />
        </div>
        <div class="campo acoes acoes-fim">
          <p-button label="Voltar" severity="secondary" routerLink="/planos" />
          <p-button type="submit" label="Salvar plano" icon="pi pi-check" [loading]="salvando()" />
        </div>
      </form>
    </div>
  `,
  styles: `
    .itens { gap: 0.75rem; }
    .item { padding: 0.75rem; border: 1px solid var(--forja-borda); border-radius: 10px; }
    .remover { justify-content: flex-end; }
  `,
})
export default class PlanoCadastro implements OnInit {
  readonly id = input<string>();
  readonly usuarioId = input<string>();
  private readonly planos = inject(PlanoService);
  private readonly catalogo = inject(CatalogoService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly erros = inject(ErrorHandlerService);
  private readonly fb = inject(FormBuilder);

  protected readonly exercicios = signal<Exercicio[]>([]);
  protected readonly salvando = signal(false);
  /** Dono do plano em edição (o treinador edita planos de outros jogadores). */
  private donoOriginal: number | null = null;
  protected readonly form = this.fb.group({
    nome: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(100)]),
    descricao: this.fb.control<string | null>(null, Validators.maxLength(500)),
    ativo: this.fb.nonNullable.control(true),
    itens: this.fb.array([this.novoItem()]),
  });

  get itens(): FormArray {
    return this.form.controls.itens;
  }

  ngOnInit(): void {
    this.catalogo.listarExercicios(null, true).subscribe({ next: (lista) => this.exercicios.set(lista), error: (e) => this.erros.handle(e) });
    const id = this.id();
    if (id) {
      this.planos.buscar(Number(id)).subscribe({
        next: (plano) => {
          this.donoOriginal = plano.usuario.id;
          this.itens.clear();
          plano.itens.forEach((item) => this.itens.push(this.novoItem(item)));
          this.form.patchValue({ nome: plano.nome, descricao: plano.descricao, ativo: plano.ativo });
        },
        error: (erro) => this.erros.handle(erro),
      });
    }
  }

  private novoItem(item?: ItemPlano) {
    return this.fb.group({
      exercicioId: this.fb.control<number | null>(item?.exercicio?.id ?? null, Validators.required),
      seriesAlvo: this.fb.control<number | null>(item?.seriesAlvo ?? 3, [Validators.required, Validators.min(1), Validators.max(20)]),
      repeticoesAlvo: this.fb.control<number | null>(item?.repeticoesAlvo ?? 10, [Validators.required, Validators.min(1), Validators.max(100)]),
      descansoSegundos: this.fb.control<number | null>(item?.descansoSegundos ?? 90, [Validators.min(0), Validators.max(900)]),
      observacao: this.fb.control<string | null>(item?.observacao ?? null),
    });
  }

  adicionarItem(): void {
    this.itens.push(this.novoItem());
  }

  removerItem(indice: number): void {
    this.itens.removeAt(indice);
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const meuId = this.auth.usuarioId()!;
    const dono = this.donoOriginal ?? (this.usuarioId() ? Number(this.usuarioId()) : meuId);
    const corpo = {
      nome: v.nome.trim(),
      descricao: v.descricao || null,
      ativo: v.ativo,
      // Treinador montando ou editando o plano de outro jogador fica registrado como autor.
      autorId: dono === meuId ? null : meuId,
      itens: v.itens.map((item: any) => ({ ...item, observacao: item.observacao || null })),
    };
    this.salvando.set(true);
    const requisicao = this.id() ? this.planos.atualizar(Number(this.id()), corpo) : this.planos.criar(dono, corpo);
    requisicao.subscribe({
      next: () => {
        this.erros.sucesso('Plano salvo.');
        this.router.navigate(['/planos']);
      },
      error: (erro) => {
        this.salvando.set(false);
        this.erros.handle(erro);
      },
    });
  }
}

import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TextareaModule } from 'primeng/textarea';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { Equipamento, GrupoMuscular, TipoExercicio } from '../../core/modelos';
import { EQUIPAMENTOS, TIPOS_EXERCICIO, opcoes } from '../../shared/rotulos';
import { CatalogoService } from './catalogo.service';

/** Cadastro e edição de exercício (aulas 09 e 10: tela de cadastro e validações). */
@Component({
  selector: 'app-exercicio-cadastro',
  imports: [ReactiveFormsModule, RouterLink, ButtonModule, InputTextModule, SelectModule, TextareaModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina">
        <h1>{{ id() ? 'Editar exercício' : 'Novo exercício' }}</h1>
      </div>
      <form class="painel formulario" [formGroup]="form" (ngSubmit)="salvar()">
        <div class="campo col-6">
          <label for="nome">Nome</label>
          <input pInputText id="nome" formControlName="nome" maxlength="100" />
          @if (form.controls.nome.touched && form.controls.nome.invalid) {
            <small class="erro">Informe o nome (até 100 caracteres).</small>
          }
        </div>
        <div class="campo col-6">
          <label for="grupo">Grupo muscular</label>
          <p-select inputId="grupo" formControlName="grupoMuscularId" [options]="grupos()" optionLabel="nome" optionValue="id" placeholder="Escolha" />
          @if (form.controls.grupoMuscularId.touched && form.controls.grupoMuscularId.invalid) {
            <small class="erro">Escolha o grupo muscular.</small>
          }
        </div>
        <div class="campo col-6">
          <label for="tipo">Tipo</label>
          <p-select inputId="tipo" formControlName="tipo" [options]="tipos" />
        </div>
        <div class="campo col-6">
          <label for="equipamento">Equipamento</label>
          <p-select inputId="equipamento" formControlName="equipamento" [options]="equipamentos" />
        </div>
        <div class="campo">
          <label for="descricao">Descrição</label>
          <textarea pTextarea id="descricao" formControlName="descricao" rows="3" maxlength="500"></textarea>
        </div>
        <div class="campo acoes acoes-fim">
          <p-button label="Voltar" severity="secondary" routerLink="/exercicios" />
          <p-button type="submit" label="Salvar" icon="pi pi-check" [loading]="salvando()" />
        </div>
      </form>
    </div>
  `,
})
export default class ExercicioCadastro implements OnInit {
  readonly id = input<string>();
  private readonly catalogo = inject(CatalogoService);
  private readonly router = inject(Router);
  private readonly erros = inject(ErrorHandlerService);
  private readonly fb = inject(FormBuilder);

  protected readonly tipos = opcoes(TIPOS_EXERCICIO);
  protected readonly equipamentos = opcoes(EQUIPAMENTOS);
  protected readonly grupos = signal<GrupoMuscular[]>([]);
  protected readonly salvando = signal(false);
  protected readonly form = this.fb.group({
    nome: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(100)]),
    grupoMuscularId: this.fb.control<number | null>(null, Validators.required),
    tipo: this.fb.nonNullable.control<TipoExercicio>('COMPOSTO', Validators.required),
    equipamento: this.fb.nonNullable.control<Equipamento>('BARRA', Validators.required),
    descricao: this.fb.control<string | null>(null, Validators.maxLength(500)),
  });

  ngOnInit(): void {
    this.catalogo.listarGrupos().subscribe({ next: (lista) => this.grupos.set(lista), error: (e) => this.erros.handle(e) });
    const id = this.id();
    if (id) {
      this.catalogo.buscarExercicio(Number(id)).subscribe({
        next: (e) =>
          this.form.setValue({ nome: e.nome, grupoMuscularId: e.grupoMuscular.id, tipo: e.tipo, equipamento: e.equipamento, descricao: e.descricao }),
        error: (erro) => this.erros.handle(erro),
      });
    }
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.salvando.set(true);
    this.catalogo
      .salvarExercicio(this.id() ? Number(this.id()) : null, {
        nome: v.nome.trim(),
        grupoMuscularId: v.grupoMuscularId!,
        tipo: v.tipo,
        equipamento: v.equipamento,
        descricao: v.descricao || null,
      })
      .subscribe({
        next: () => {
          this.erros.sucesso('Exercício salvo.');
          this.router.navigate(['/exercicios']);
        },
        error: (erro) => {
          this.salvando.set(false);
          this.erros.handle(erro);
        },
      });
  }
}

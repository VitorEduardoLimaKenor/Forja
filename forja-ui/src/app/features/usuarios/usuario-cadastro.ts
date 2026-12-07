import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { MultiSelectModule } from 'primeng/multiselect';
import { PasswordModule } from 'primeng/password';
import { TagModule } from 'primeng/tag';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { NomePapel, Usuario } from '../../core/modelos';
import { PAPEIS, opcoes } from '../../shared/rotulos';
import { UsuarioService } from './usuario.service';

/** Cadastro de usuário pelo administrador (com papéis) e edição de nome e e-mail. */
@Component({
  selector: 'app-usuario-cadastro',
  imports: [ReactiveFormsModule, RouterLink, ButtonModule, InputTextModule, MultiSelectModule, PasswordModule, TagModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina"><h1>{{ id() ? 'Editar usuário' : 'Novo usuário' }}</h1></div>
      <form class="painel formulario" [formGroup]="form" (ngSubmit)="salvar()">
        <div class="campo col-6">
          <label for="nome">Nome</label>
          <input pInputText id="nome" formControlName="nome" maxlength="100" />
          @if (form.controls.nome.touched && form.controls.nome.invalid) { <small class="erro">Informe o nome.</small> }
        </div>
        <div class="campo col-6">
          <label for="email">E-mail</label>
          <input pInputText id="email" type="email" formControlName="email" maxlength="150" />
          @if (form.controls.email.touched && form.controls.email.invalid) { <small class="erro">Informe um e-mail válido.</small> }
        </div>
        @if (!id()) {
          <div class="campo col-6">
            <label for="senha">Senha inicial</label>
            <p-password inputId="senha" formControlName="senha" [toggleMask]="true" [feedback]="false" />
            @if (form.controls.senha.touched && form.controls.senha.invalid) { <small class="erro">Entre 8 e 72 caracteres.</small> }
          </div>
          <div class="campo col-6">
            <label for="papeis">Papéis</label>
            <p-multiselect inputId="papeis" formControlName="papeis" [options]="opcoesPapeis" display="chip" placeholder="Jogador (padrão)" />
          </div>
        } @else if (usuario(); as u) {
          <div class="campo">
            <label>Papéis</label>
            <div class="acoes">
              @for (papel of u.papeis; track papel) { <p-tag [value]="rotulosPapeis[papel]" /> }
            </div>
          </div>
        }
        <div class="campo acoes acoes-fim">
          <p-button label="Voltar" severity="secondary" routerLink="/usuarios" />
          <p-button type="submit" label="Salvar" icon="pi pi-check" [loading]="salvando()" />
        </div>
      </form>
    </div>
  `,
  styles: `:host ::ng-deep .p-password, :host ::ng-deep .p-password input { width: 100%; }`,
})
export default class UsuarioCadastro implements OnInit {
  readonly id = input<string>();
  private readonly usuarioService = inject(UsuarioService);
  private readonly router = inject(Router);
  private readonly erros = inject(ErrorHandlerService);
  private readonly fb = inject(FormBuilder);

  protected readonly opcoesPapeis = opcoes(PAPEIS);
  protected readonly rotulosPapeis = PAPEIS;
  protected readonly usuario = signal<Usuario | null>(null);
  protected readonly salvando = signal(false);
  protected readonly form = this.fb.nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    senha: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    papeis: [[] as NomePapel[]],
  });

  ngOnInit(): void {
    const id = this.id();
    if (id) {
      this.form.controls.senha.disable();
      this.usuarioService.buscar(Number(id)).subscribe({
        next: (u) => {
          this.usuario.set(u);
          this.form.patchValue({ nome: u.nome, email: u.email });
        },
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
    const id = this.id();
    const requisicao = id
      ? this.usuarioService.atualizar(Number(id), v.nome.trim(), v.email.trim())
      : this.usuarioService.criar(v.nome.trim(), v.email.trim(), v.senha, v.papeis);
    this.salvando.set(true);
    requisicao.subscribe({
      next: () => {
        this.erros.sucesso('Usuário salvo.');
        this.router.navigate(['/usuarios']);
      },
      error: (erro) => {
        this.salvando.set(false);
        this.erros.handle(erro);
      },
    });
  }
}

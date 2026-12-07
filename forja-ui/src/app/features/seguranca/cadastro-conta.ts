import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { PasswordModule } from 'primeng/password';
import { switchMap } from 'rxjs';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { UsuarioService } from '../usuarios/usuario.service';
import { AuthService } from './auth.service';

/** Cadastro público do jogador (POST /api/usuarios sem token), seguido do login automático. */
@Component({
  selector: 'app-cadastro-conta',
  imports: [ReactiveFormsModule, RouterLink, ButtonModule, InputTextModule, PasswordModule],
  template: `
    <div class="tela-login">
      <div class="arte" aria-hidden="true"></div>
      <section class="cartao">
        <img src="arte/logo.svg" alt="Forja" class="logo" />
        <h2>Crie a sua conta</h2>
        <form [formGroup]="form" (ngSubmit)="cadastrar()" class="formulario">
          <div class="campo">
            <label for="nome">Nome</label>
            <input pInputText id="nome" formControlName="nome" autocomplete="name" />
            @if (form.controls.nome.touched && form.controls.nome.invalid) {
              <small class="erro">Informe o seu nome.</small>
            }
          </div>
          <div class="campo">
            <label for="email">E-mail</label>
            <input pInputText id="email" type="email" formControlName="email" autocomplete="email" />
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <small class="erro">Informe um e-mail válido.</small>
            }
          </div>
          <div class="campo">
            <label for="senha">Senha</label>
            <p-password inputId="senha" formControlName="senha" [toggleMask]="true" promptLabel="Mínimo de 8 caracteres"
              weakLabel="Fraca" mediumLabel="Média" strongLabel="Forte" autocomplete="new-password" />
            @if (form.controls.senha.touched && form.controls.senha.invalid) {
              <small class="erro">A senha precisa ter entre 8 e 72 caracteres.</small>
            }
          </div>
          <div class="campo">
            <p-button type="submit" label="Criar conta" icon="pi pi-user-plus" [loading]="enviando()" styleClass="w-full" />
          </div>
        </form>
        <p class="rodape">Já tem conta? <a routerLink="/login">Entrar</a></p>
      </section>
    </div>
  `,
  styleUrl: './login.scss',
})
export default class CadastroConta {
  private readonly usuarios = inject(UsuarioService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly enviando = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    senha: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  cadastrar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    const { nome, email, senha } = this.form.getRawValue();
    this.usuarios
      .criar(nome.trim(), email.trim(), senha)
      .pipe(switchMap(() => this.auth.login(email.trim(), senha)))
      .subscribe({
        next: () => {
          this.erros.sucesso('Conta criada! Agora crie o seu personagem.');
          this.router.navigate(['/painel']);
        },
        error: (erro) => {
          this.enviando.set(false);
          this.erros.handle(erro);
        },
      });
  }
}

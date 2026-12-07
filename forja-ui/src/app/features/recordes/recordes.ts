import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { Exercicio, Recorde, Usuario } from '../../core/modelos';
import { ARTE_VAZIO } from '../../shared/arte';
import { TIPOS_RECORDE } from '../../shared/rotulos';
import { CatalogoService } from '../catalogo/catalogo.service';
import { AuthService } from '../seguranca/auth.service';
import { SessaoService } from '../sessoes/sessao.service';
import { UsuarioService } from '../usuarios/usuario.service';

/** Recordes pessoais por exercício (maior carga, maior 1RM estimado e maior volume em uma série). */
@Component({
  selector: 'app-recordes',
  imports: [FormsModule, DatePipe, DecimalPipe, SelectModule, TableModule, TagModule],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina">
        <div>
          <h1>Recordes pessoais</h1>
          <p>Atualizados automaticamente ao finalizar cada treino.</p>
        </div>
      </div>
      <div class="painel formulario">
        @if (acompanhaJogadores()) {
          <div class="campo col-6">
            <label for="usuario">Jogador</label>
            <p-select inputId="usuario" [(ngModel)]="usuarioId" [options]="usuarios()" optionLabel="nome" optionValue="id"
              [filter]="true" (onChange)="carregar()" />
          </div>
        }
        <div class="campo col-6">
          <label for="exercicio">Exercício</label>
          <p-select inputId="exercicio" [(ngModel)]="exercicioId" [options]="exercicios()" optionLabel="nome" optionValue="id"
            [filter]="true" [showClear]="true" placeholder="Todos" (onChange)="carregar()" />
        </div>
      </div>
      <p-table class="painel tabela" [value]="recordes()" [loading]="carregando()" rowGroupMode="subheader" groupRowsBy="exercicio.nome">
        <ng-template #header>
          <tr><th>Recorde</th><th class="numero">Valor</th><th>Alcançado em</th></tr>
        </ng-template>
        <ng-template #groupheader let-recorde>
          <tr><td colspan="3"><strong class="texto-ouro">{{ recorde.exercicio.nome }}</strong></td></tr>
        </ng-template>
        <ng-template #body let-recorde>
          <tr>
            <td>{{ tipos[recorde.tipo] }}</td>
            <td class="numero"><strong>{{ recorde.valor | number: '1.0-2' }} kg</strong></td>
            <td>{{ recorde.alcancadoEm | date: 'dd/MM/yyyy HH:mm' }}</td>
          </tr>
        </ng-template>
        <ng-template #emptymessage>
          <tr><td colspan="3" class="vazio"><img [src]="arteVazio" alt="" />Nenhum recorde ainda. Finalize um treino!</td></tr>
        </ng-template>
      </p-table>
    </div>
  `,
})
export default class Recordes implements OnInit {
  private readonly sessoes = inject(SessaoService);
  private readonly catalogo = inject(CatalogoService);
  private readonly usuarioService = inject(UsuarioService);
  private readonly auth = inject(AuthService);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly tipos = TIPOS_RECORDE;
  protected readonly arteVazio = ARTE_VAZIO;
  protected readonly acompanhaJogadores = computed(() => this.auth.temPermissao('ROLE_ACOMPANHAR_JOGADORES'));
  protected readonly recordes = signal<Recorde[]>([]);
  protected readonly exercicios = signal<Exercicio[]>([]);
  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly carregando = signal(false);
  protected usuarioId: number | null = null;
  protected exercicioId: number | null = null;

  ngOnInit(): void {
    this.usuarioId = this.auth.usuarioId();
    this.catalogo.listarExercicios().subscribe({ next: (lista) => this.exercicios.set(lista), error: (e) => this.erros.handle(e) });
    if (this.acompanhaJogadores()) {
      this.usuarioService.listar(true).subscribe({ next: (lista) => this.usuarios.set(lista), error: (e) => this.erros.handle(e) });
    }
    this.carregar();
  }

  carregar(): void {
    if (!this.usuarioId) return;
    this.carregando.set(true);
    this.sessoes.recordes(this.usuarioId, this.exercicioId).subscribe({
      next: (lista) => {
        this.recordes.set(lista);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.erros.handle(erro);
      },
    });
  }
}

import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { TabsModule } from 'primeng/tabs';
import { TagModule } from 'primeng/tag';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { Conquista, Recompensa, TipoAtributo } from '../../core/modelos';
import { medalhaDaConquista } from '../../shared/arte';
import { ATRIBUTOS } from '../../shared/rotulos';
import { AuthService } from '../seguranca/auth.service';
import { ProgressaoService } from './progressao.service';

/** Catálogo do RPG: conquistas e as recompensas que elas e as missões concedem. */
@Component({
  selector: 'app-catalogo-progressao',
  imports: [
    ReactiveFormsModule, ButtonModule, DialogModule, InputNumberModule, InputTextModule, SelectModule, TableModule, TabsModule,
    TagModule, TooltipModule,
  ],
  template: `
    <div class="pagina">
      <div class="cabecalho-pagina">
        <div>
          <h1>Conquistas e recompensas</h1>
          <p>O motor de progressão concede as conquistas ao finalizar treinos; as recompensas dão experiência e atributos.</p>
        </div>
      </div>
      <p-tabs value="conquistas">
        <p-tablist>
          <p-tab value="conquistas">Conquistas</p-tab>
          <p-tab value="recompensas">Recompensas</p-tab>
        </p-tablist>
        <p-tabpanels>
          <p-tabpanel value="conquistas">
            @if (podeCadastrar()) {
              <div class="acoes acoes-fim"><p-button label="Nova conquista" icon="pi pi-plus" (onClick)="abrirConquista(null)" /></div>
            }
            <p-table [value]="conquistas()">
              <ng-template #header>
                <tr><th></th><th>Código</th><th>Nome</th><th>Regra</th><th>Recompensa</th>@if (podeCadastrar()) { <th></th> }</tr>
              </ng-template>
              <ng-template #body let-c>
                <tr>
                  <td><img [src]="medalha(c.codigo)" alt="" width="40" height="40" /></td>
                  <td><code>{{ c.codigo }}</code></td>
                  <td><strong>{{ c.nome }}</strong><br /><small class="texto-suave">{{ c.descricao }}</small></td>
                  <td>{{ c.regra }}</td>
                  <td>{{ c.recompensa?.nome ?? '-' }}</td>
                  @if (podeCadastrar()) {
                    <td>
                      <div class="acoes">
                        <p-button icon="pi pi-pencil" [rounded]="true" [text]="true" (onClick)="abrirConquista(c)" />
                        @if (podeRemover()) {
                          <p-button icon="pi pi-trash" [rounded]="true" [text]="true" severity="danger" (onClick)="excluirConquista(c)" />
                        }
                      </div>
                    </td>
                  }
                </tr>
              </ng-template>
            </p-table>
          </p-tabpanel>
          <p-tabpanel value="recompensas">
            @if (podeCadastrar()) {
              <div class="acoes acoes-fim"><p-button label="Nova recompensa" icon="pi pi-plus" (onClick)="abrirRecompensa(null)" /></div>
            }
            <p-table [value]="recompensas()">
              <ng-template #header>
                <tr><th>Nome</th><th class="numero">Experiência</th><th>Atributo</th>@if (podeCadastrar()) { <th></th> }</tr>
              </ng-template>
              <ng-template #body let-r>
                <tr>
                  <td><strong>{{ r.nome }}</strong><br /><small class="texto-suave">{{ r.descricao }}</small></td>
                  <td class="numero texto-brasa">+{{ r.experiencia }} XP</td>
                  <td>
                    @if (r.tipoAtributo) {
                      <p-tag [value]="'+' + r.pontosAtributo + ' ' + atributos[r.tipoAtributo].rotulo" severity="success" />
                    } @else { - }
                  </td>
                  @if (podeCadastrar()) {
                    <td>
                      <div class="acoes">
                        <p-button icon="pi pi-pencil" [rounded]="true" [text]="true" (onClick)="abrirRecompensa(r)" />
                        @if (podeRemover()) {
                          <p-button icon="pi pi-trash" [rounded]="true" [text]="true" severity="danger" (onClick)="excluirRecompensa(r)" />
                        }
                      </div>
                    </td>
                  }
                </tr>
              </ng-template>
            </p-table>
          </p-tabpanel>
        </p-tabpanels>
      </p-tabs>
    </div>

    <p-dialog [header]="conquistaEmEdicao() ? 'Editar conquista' : 'Nova conquista'" [visible]="dialogoConquista()"
      (visibleChange)="dialogoConquista.set($event)" [modal]="true" [style]="{ width: '34rem' }">
      <form [formGroup]="formConquista" (ngSubmit)="salvarConquista()" class="formulario">
        <div class="campo col-6">
          <label for="codigo">Código</label>
          <input pInputText id="codigo" formControlName="codigo" placeholder="EX: CEM_SESSOES" />
          @if (formConquista.controls.codigo.touched && formConquista.controls.codigo.invalid) {
            <small class="erro">Letras maiúsculas, números e _.</small>
          }
        </div>
        <div class="campo col-6">
          <label for="nomeC">Nome</label>
          <input pInputText id="nomeC" formControlName="nome" />
        </div>
        <div class="campo"><label for="descC">Descrição</label><input pInputText id="descC" formControlName="descricao" /></div>
        <div class="campo"><label for="regra">Regra</label><input pInputText id="regra" formControlName="regra" /></div>
        <div class="campo">
          <label for="recompensa">Recompensa</label>
          <p-select inputId="recompensa" formControlName="recompensaId" [options]="recompensas()" optionLabel="nome" optionValue="id" [showClear]="true" appendTo="body" />
        </div>
        <div class="campo acoes acoes-fim">
          <p-button label="Cancelar" severity="secondary" (onClick)="dialogoConquista.set(false)" />
          <p-button type="submit" label="Salvar" icon="pi pi-check" />
        </div>
      </form>
    </p-dialog>

    <p-dialog [header]="recompensaEmEdicao() ? 'Editar recompensa' : 'Nova recompensa'" [visible]="dialogoRecompensa()"
      (visibleChange)="dialogoRecompensa.set($event)" [modal]="true" [style]="{ width: '34rem' }">
      <form [formGroup]="formRecompensa" (ngSubmit)="salvarRecompensa()" class="formulario">
        <div class="campo"><label for="nomeR">Nome</label><input pInputText id="nomeR" formControlName="nome" /></div>
        <div class="campo"><label for="descR">Descrição</label><input pInputText id="descR" formControlName="descricao" /></div>
        <div class="campo col-4">
          <label for="xp">Experiência</label>
          <p-inputnumber inputId="xp" formControlName="experiencia" [min]="0" [max]="10000" />
        </div>
        <div class="campo col-4">
          <label for="atributo">Atributo</label>
          <p-select inputId="atributo" formControlName="tipoAtributo" [options]="opcoesAtributo" [showClear]="true" appendTo="body" />
        </div>
        <div class="campo col-4">
          <label for="pontos">Pontos</label>
          <p-inputnumber inputId="pontos" formControlName="pontosAtributo" [min]="0" [max]="10" />
        </div>
        <div class="campo acoes acoes-fim">
          <p-button label="Cancelar" severity="secondary" (onClick)="dialogoRecompensa.set(false)" />
          <p-button type="submit" label="Salvar" icon="pi pi-check" />
        </div>
      </form>
    </p-dialog>
  `,
})
export default class CatalogoProgressao implements OnInit {
  private readonly progressao = inject(ProgressaoService);
  private readonly auth = inject(AuthService);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly erros = inject(ErrorHandlerService);
  private readonly fb = inject(FormBuilder);

  protected readonly atributos = ATRIBUTOS;
  protected readonly opcoesAtributo = Object.entries(ATRIBUTOS).map(([value, a]) => ({ label: a.rotulo, value }));
  protected readonly podeCadastrar = computed(() => this.auth.temPermissao('ROLE_CADASTRAR_CATALOGO'));
  protected readonly podeRemover = computed(() => this.auth.temPermissao('ROLE_REMOVER_CATALOGO'));
  protected readonly conquistas = signal<Conquista[]>([]);
  protected readonly recompensas = signal<Recompensa[]>([]);
  protected readonly dialogoConquista = signal(false);
  protected readonly dialogoRecompensa = signal(false);
  protected readonly conquistaEmEdicao = signal<Conquista | null>(null);
  protected readonly recompensaEmEdicao = signal<Recompensa | null>(null);

  protected readonly formConquista = this.fb.group({
    codigo: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(50), Validators.pattern(/^[A-Z0-9_]+$/)]),
    nome: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(100)]),
    descricao: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(255)]),
    regra: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(255)]),
    recompensaId: this.fb.control<number | null>(null),
  });

  protected readonly formRecompensa = this.fb.group({
    nome: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(100)]),
    descricao: this.fb.control<string | null>(null, Validators.maxLength(255)),
    experiencia: this.fb.control<number | null>(50, [Validators.required, Validators.min(0), Validators.max(10000)]),
    tipoAtributo: this.fb.control<TipoAtributo | null>(null),
    pontosAtributo: this.fb.control<number | null>(0, [Validators.min(0), Validators.max(10)]),
  });

  ngOnInit(): void {
    this.carregar();
  }

  medalha(codigo: string): string {
    return medalhaDaConquista(codigo, true);
  }

  carregar(): void {
    this.progressao.listarConquistas().subscribe({ next: (lista) => this.conquistas.set(lista), error: (e) => this.erros.handle(e) });
    this.progressao.listarRecompensas().subscribe({ next: (lista) => this.recompensas.set(lista), error: (e) => this.erros.handle(e) });
  }

  abrirConquista(conquista: Conquista | null): void {
    this.conquistaEmEdicao.set(conquista);
    this.formConquista.reset({
      codigo: conquista?.codigo ?? '',
      nome: conquista?.nome ?? '',
      descricao: conquista?.descricao ?? '',
      regra: conquista?.regra ?? '',
      recompensaId: conquista?.recompensa?.id ?? null,
    });
    this.dialogoConquista.set(true);
  }

  salvarConquista(): void {
    if (this.formConquista.invalid) {
      this.formConquista.markAllAsTouched();
      return;
    }
    this.progressao.salvarConquista(this.conquistaEmEdicao()?.id ?? null, this.formConquista.getRawValue()).subscribe({
      next: () => {
        this.dialogoConquista.set(false);
        this.erros.sucesso('Conquista salva.');
        this.carregar();
      },
      error: (erro) => this.erros.handle(erro),
    });
  }

  excluirConquista(conquista: Conquista): void {
    this.confirmar(`Excluir a conquista "${conquista.nome}"?`, () =>
      this.progressao.excluirConquista(conquista.id).subscribe({
        next: () => this.carregar(),
        error: (erro) => this.erros.handle(erro),
      }),
    );
  }

  abrirRecompensa(recompensa: Recompensa | null): void {
    this.recompensaEmEdicao.set(recompensa);
    this.formRecompensa.reset({
      nome: recompensa?.nome ?? '',
      descricao: recompensa?.descricao ?? null,
      experiencia: recompensa?.experiencia ?? 50,
      tipoAtributo: recompensa?.tipoAtributo ?? null,
      pontosAtributo: recompensa?.pontosAtributo ?? 0,
    });
    this.dialogoRecompensa.set(true);
  }

  salvarRecompensa(): void {
    if (this.formRecompensa.invalid) {
      this.formRecompensa.markAllAsTouched();
      return;
    }
    const v = this.formRecompensa.getRawValue();
    this.progressao
      .salvarRecompensa(this.recompensaEmEdicao()?.id ?? null, {
        nome: v.nome.trim(),
        descricao: v.descricao || null,
        experiencia: v.experiencia ?? 0,
        tipoAtributo: v.tipoAtributo,
        pontosAtributo: v.tipoAtributo ? (v.pontosAtributo ?? 0) : 0,
      })
      .subscribe({
        next: () => {
          this.dialogoRecompensa.set(false);
          this.erros.sucesso('Recompensa salva.');
          this.carregar();
        },
        error: (erro) => this.erros.handle(erro),
      });
  }

  excluirRecompensa(recompensa: Recompensa): void {
    this.confirmar(`Excluir a recompensa "${recompensa.nome}"?`, () =>
      this.progressao.excluirRecompensa(recompensa.id).subscribe({
        next: () => this.carregar(),
        error: (erro) => this.erros.handle(erro),
      }),
    );
  }

  private confirmar(mensagem: string, acao: () => void): void {
    this.confirmacao.confirm({
      header: 'Confirmar exclusão',
      message: mensagem,
      icon: 'pi pi-trash',
      acceptButtonProps: { label: 'Excluir', severity: 'danger' },
      rejectButtonProps: { label: 'Cancelar', severity: 'secondary', outlined: true },
      accept: acao,
    });
  }
}

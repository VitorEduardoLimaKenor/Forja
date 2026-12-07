import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { ProgressBarModule } from 'primeng/progressbar';
import { SkeletonModule } from 'primeng/skeleton';
import { TagModule } from 'primeng/tag';
import { TooltipModule } from 'primeng/tooltip';
import { forkJoin } from 'rxjs';

import { ErrorHandlerService } from '../../core/error-handler.service';
import {
  Conquista,
  ConquistaObtida,
  EventoProgressao,
  Missao,
  ObjetivoPessoal,
  Personagem,
  SessaoResumo,
  experienciaParaNivel,
} from '../../core/modelos';
import { ARTE_CHEFE, avatarDaClasse, iconeDoAtributo, medalhaDaConquista } from '../../shared/arte';
import { ATRIBUTOS, EVENTOS, OBJETIVOS } from '../../shared/rotulos';
import { ProgressaoService } from '../progressao/progressao.service';
import { AuthService } from '../seguranca/auth.service';
import { SessaoService } from '../sessoes/sessao.service';

/** Tela inicial: o personagem do jogador e a jornada dele. Sem personagem, mostra a criação. */
@Component({
  selector: 'app-painel',
  imports: [
    ReactiveFormsModule, RouterLink, DatePipe, DecimalPipe, ButtonModule, InputTextModule, InputNumberModule,
    ProgressBarModule, SkeletonModule, TagModule, TooltipModule,
  ],
  templateUrl: './painel.html',
  styleUrl: './painel.scss',
})
export default class Painel implements OnInit {
  private readonly progressao = inject(ProgressaoService);
  private readonly sessoes = inject(SessaoService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly carregando = signal(true);
  protected readonly semPersonagem = signal(false);
  protected readonly personagem = signal<Personagem | null>(null);
  protected readonly missoes = signal<Missao[]>([]);
  protected readonly catalogo = signal<Conquista[]>([]);
  protected readonly obtidas = signal<ConquistaObtida[]>([]);
  protected readonly eventos = signal<EventoProgressao[]>([]);
  protected readonly emAndamento = signal<SessaoResumo | null>(null);
  protected readonly criando = signal(false);

  protected readonly objetivos = Object.entries(OBJETIVOS).map(([valor, info]) => ({ valor: valor as ObjetivoPessoal, ...info }));
  protected readonly rotulosAtributo = ATRIBUTOS;
  protected readonly rotulosEvento = EVENTOS;
  protected readonly arteChefe = ARTE_CHEFE;
  protected readonly avatar = avatarDaClasse;
  protected readonly iconeAtributo = iconeDoAtributo;

  protected readonly form = inject(FormBuilder).nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(50)]],
    objetivoPrincipal: ['FORCA' as ObjetivoPessoal, Validators.required],
    frequenciaSemanalAlvo: [3, [Validators.required, Validators.min(1), Validators.max(7)]],
  });

  protected readonly progressoNivel = computed(() => {
    const p = this.personagem();
    if (!p) return { atual: 0, necessario: 1, percentual: 0 };
    const base = experienciaParaNivel(p.nivel);
    const proximo = experienciaParaNivel(p.nivel + 1);
    const atual = p.experienciaTotal - base;
    const necessario = proximo - base;
    return { atual, necessario, percentual: Math.round((atual / necessario) * 100) };
  });

  protected readonly missoesAtivas = computed(() => this.missoes().filter((m) => m.status === 'ATIVA' && m.tipo !== 'CHEFE'));
  protected readonly chefe = computed(() => this.missoes().find((m) => m.status === 'ATIVA' && m.tipo === 'CHEFE') ?? null);
  protected readonly missoesConcluidas = computed(() => this.missoes().filter((m) => m.status === 'CONCLUIDA').length);
  protected readonly conquistas = computed(() => {
    const obtidas = new Map(this.obtidas().map((o) => [o.conquistaId, o]));
    return this.catalogo().map((c) => ({
      ...c,
      obtidaEm: obtidas.get(c.id)?.obtidaEm ?? null,
      imagem: medalhaDaConquista(c.codigo, obtidas.has(c.id)),
    }));
  });

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    const usuarioId = this.auth.usuarioId()!;
    this.carregando.set(true);
    this.progressao.personagemDoUsuario(usuarioId).subscribe({
      next: (personagem) => {
        this.personagem.set(personagem);
        this.semPersonagem.set(false);
        this.carregarJornada(personagem.id, usuarioId);
      },
      error: (erro: HttpErrorResponse) => {
        this.carregando.set(false);
        if (erro.status === 404) {
          this.semPersonagem.set(true);
          this.form.controls.nome.setValue(this.auth.nomeUsuario().split(' ')[0]);
        } else {
          this.erros.handle(erro);
        }
      },
    });
  }

  private carregarJornada(personagemId: number, usuarioId: number): void {
    forkJoin({
      missoes: this.progressao.missoes(personagemId),
      catalogo: this.progressao.listarConquistas(),
      obtidas: this.progressao.conquistasObtidas(personagemId),
      eventos: this.progressao.eventos(personagemId),
      andamento: this.sessoes.pesquisar({ usuarioId, status: 'EM_ANDAMENTO', pagina: 0, itensPorPagina: 1 }),
    }).subscribe({
      next: (dados) => {
        this.missoes.set(dados.missoes);
        this.catalogo.set(dados.catalogo);
        this.obtidas.set(dados.obtidas);
        this.eventos.set(dados.eventos.slice(0, 12));
        this.emAndamento.set(dados.andamento.content[0] ?? null);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  criarPersonagem(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { nome, objetivoPrincipal, frequenciaSemanalAlvo } = this.form.getRawValue();
    this.criando.set(true);
    this.progressao.criarPersonagem(this.auth.usuarioId()!, nome.trim(), objetivoPrincipal, frequenciaSemanalAlvo).subscribe({
      next: () => {
        this.criando.set(false);
        this.erros.sucesso('Seu herói foi forjado! A primeira missão e o primeiro chefe já estão esperando.');
        this.carregar();
      },
      error: (erro) => {
        this.criando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  irParaTreino(): void {
    const andamento = this.emAndamento();
    this.router.navigate(andamento ? ['/sessoes', andamento.id] : ['/sessoes', 'nova']);
  }

  percentual(atual: number, alvo: number): number {
    return alvo > 0 ? Math.min(100, Math.round((atual / alvo) * 100)) : 0;
  }

  nomeClasse(objetivo: string): string {
    return OBJETIVOS[objetivo]?.classe ?? objetivo;
  }

  percentualAtributo(experiencia: number): number {
    return experiencia % 100;
  }

  vidaChefe(missao: Missao): number {
    return missao.vidaTotalChefe ? Math.round(((missao.vidaRestanteChefe ?? 0) / missao.vidaTotalChefe) * 100) : 0;
  }
}

import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputNumberModule } from 'primeng/inputnumber';
import { SelectModule } from 'primeng/select';
import { SelectButtonModule } from 'primeng/selectbutton';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { TextareaModule } from 'primeng/textarea';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { EventoProgressao, Exercicio, PlanoTreino, Recorde, Serie, Sessao, TipoSerie } from '../../core/modelos';
import { ARTE_VAZIO } from '../../shared/arte';
import { EVENTOS, STATUS_SESSAO, TIPOS_RECORDE } from '../../shared/rotulos';
import { CatalogoService } from '../catalogo/catalogo.service';
import { PlanoService } from '../planos/plano.service';
import { ProgressaoService } from '../progressao/progressao.service';
import { AuthService } from '../seguranca/auth.service';
import { SerieForm, SessaoService } from './sessao.service';

/**
 * Tela do treino. Em /sessoes/nova o jogador inicia a sessão; em /sessoes/:id registra, corrige e remove séries,
 * finaliza (recordes e experiência) ou cancela. Treinos finalizados mostram as recompensas ganhas.
 */
@Component({
  selector: 'app-sessao-treino',
  imports: [
    ReactiveFormsModule, RouterLink, DatePipe, DecimalPipe, ButtonModule, DialogModule, InputNumberModule, SelectModule,
    SelectButtonModule, TableModule, TagModule, TextareaModule, TooltipModule,
  ],
  templateUrl: './sessao-treino.html',
  styleUrl: './sessao-treino.scss',
})
export default class SessaoTreino implements OnInit {
  /** Parâmetro da rota (withComponentInputBinding). Ausente em /sessoes/nova. */
  readonly id = input<string>();

  private readonly sessoes = inject(SessaoService);
  private readonly catalogo = inject(CatalogoService);
  private readonly planos = inject(PlanoService);
  private readonly progressao = inject(ProgressaoService);
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly erros = inject(ErrorHandlerService);
  private readonly fb = inject(FormBuilder);

  protected readonly status = STATUS_SESSAO;
  protected readonly tiposRecorde = TIPOS_RECORDE;
  protected readonly rotulosEvento = EVENTOS;
  protected readonly arteVazio = ARTE_VAZIO;
  protected readonly tiposSerie = [
    { label: 'Trabalho', value: 'TRABALHO' },
    { label: 'Aquecimento', value: 'AQUECIMENTO' },
  ];

  protected readonly sessao = signal<Sessao | null>(null);
  protected readonly exercicios = signal<Exercicio[]>([]);
  protected readonly listaPlanos = signal<PlanoTreino[]>([]);
  protected readonly planoDaSessao = signal<PlanoTreino | null>(null);
  protected readonly serieEmEdicao = signal<Serie | null>(null);
  protected readonly salvando = signal(false);
  protected readonly recompensas = signal<EventoProgressao[]>([]);
  protected readonly novosRecordes = signal<Recorde[]>([]);
  protected readonly dialogoRecompensas = signal(false);

  protected readonly emAndamento = computed(() => this.sessao()?.status === 'EM_ANDAMENTO');
  protected readonly podeRegistrar = computed(() => this.auth.temPermissao('ROLE_REGISTRAR_TREINO'));
  protected readonly experienciaGanha = computed(() => this.recompensas().reduce((soma, e) => soma + e.experiencia, 0));
  /** Durante o treino a API ainda não consolidou o volume; a tela soma as séries de trabalho. */
  protected readonly volume = computed(() => {
    const sessao = this.sessao();
    if (!sessao) return 0;
    return sessao.status === 'EM_ANDAMENTO'
      ? sessao.series.filter((s) => s.tipo === 'TRABALHO').reduce((soma, s) => soma + Number(s.volumeKg), 0)
      : sessao.volumeTotalKg;
  });
  protected readonly seriesTrabalho = computed(() => this.sessao()?.series.filter((s) => s.tipo === 'TRABALHO').length ?? 0);

  protected readonly formInicio = this.fb.group({
    planoTreinoId: this.fb.control<number | null>(null),
    observacoes: this.fb.control<string | null>(null, Validators.maxLength(500)),
  });

  protected readonly formSerie = this.fb.group({
    exercicioId: this.fb.control<number | null>(null, Validators.required),
    tipo: this.fb.nonNullable.control<TipoSerie>('TRABALHO', Validators.required),
    repeticoes: this.fb.control<number | null>(10, [Validators.required, Validators.min(1), Validators.max(100)]),
    cargaKg: this.fb.control<number | null>(null, [Validators.required, Validators.min(0), Validators.max(1000)]),
    rpe: this.fb.control<number | null>(null, [Validators.min(1), Validators.max(10)]),
    rir: this.fb.control<number | null>(null, [Validators.min(0), Validators.max(10)]),
  });

  ngOnInit(): void {
    this.catalogo.listarExercicios(null, true).subscribe({ next: (lista) => this.exercicios.set(lista), error: (e) => this.erros.handle(e) });
    const id = this.id();
    if (id) {
      this.carregar(Number(id));
    } else {
      this.planos.listar(this.auth.usuarioId()!).subscribe({
        next: (lista) => this.listaPlanos.set(lista.filter((plano) => plano.ativo)),
        error: (e) => this.erros.handle(e),
      });
    }
  }

  carregar(id: number): void {
    this.sessoes.buscar(id).subscribe({
      next: (sessao) => {
        this.sessao.set(sessao);
        if (sessao.planoTreino && !this.planoDaSessao()) {
          this.planos.buscar(sessao.planoTreino.id).subscribe({ next: (plano) => this.planoDaSessao.set(plano), error: () => undefined });
        }
        if (sessao.status === 'FINALIZADA' && this.recompensas().length === 0) {
          this.carregarRecompensas(sessao, false);
        }
      },
      error: (erro) => {
        this.erros.handle(erro);
        this.router.navigate(['/sessoes']);
      },
    });
  }

  iniciar(): void {
    const { planoTreinoId, observacoes } = this.formInicio.getRawValue();
    this.salvando.set(true);
    this.sessoes.iniciar(this.auth.usuarioId()!, planoTreinoId, observacoes || null).subscribe({
      next: (sessao) => {
        this.salvando.set(false);
        this.erros.sucesso('Treino iniciado. Bora!');
        this.router.navigate(['/sessoes', sessao.id]);
      },
      error: (erro) => {
        this.salvando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  usarItemDoPlano(exercicioId: number | undefined, repeticoes: number): void {
    this.formSerie.patchValue({ exercicioId: exercicioId ?? null, repeticoes, tipo: 'TRABALHO' });
  }

  salvarSerie(): void {
    const sessao = this.sessao();
    if (!sessao || this.formSerie.invalid) {
      this.formSerie.markAllAsTouched();
      return;
    }
    const valores = this.formSerie.getRawValue();
    const serie: SerieForm = {
      exercicioId: valores.exercicioId!,
      tipo: valores.tipo,
      repeticoes: valores.repeticoes!,
      cargaKg: valores.cargaKg!,
      rpe: valores.rpe,
      rir: valores.rir,
    };
    const edicao = this.serieEmEdicao();
    const requisicao = edicao
      ? this.sessoes.atualizarSerie(sessao.id, edicao.id, serie)
      : this.sessoes.adicionarSerie(sessao.id, serie);
    this.salvando.set(true);
    requisicao.subscribe({
      next: () => {
        this.salvando.set(false);
        this.cancelarEdicao(true);
        this.carregar(sessao.id);
      },
      error: (erro) => {
        this.salvando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  editarSerie(serie: Serie): void {
    this.serieEmEdicao.set(serie);
    this.formSerie.setValue({
      exercicioId: serie.exercicio.id,
      tipo: serie.tipo,
      repeticoes: serie.repeticoes,
      cargaKg: serie.cargaKg,
      rpe: serie.rpe,
      rir: serie.rir,
    });
  }

  /** Depois de salvar, mantém exercício, tipo e carga para agilizar a próxima série. */
  cancelarEdicao(manterExercicio = false): void {
    this.serieEmEdicao.set(null);
    if (!manterExercicio) {
      this.formSerie.reset({ tipo: 'TRABALHO', repeticoes: 10 });
    }
  }

  removerSerie(serie: Serie): void {
    const sessao = this.sessao()!;
    this.sessoes.removerSerie(sessao.id, serie.id).subscribe({
      next: () => this.carregar(sessao.id),
      error: (erro) => this.erros.handle(erro),
    });
  }

  finalizar(): void {
    const sessao = this.sessao()!;
    this.confirmacao.confirm({
      header: 'Finalizar treino',
      message: `Finalizar com ${this.seriesTrabalho()} séries de trabalho? Depois disso as séries não podem mais ser alteradas.`,
      icon: 'pi pi-flag',
      acceptButtonProps: { label: 'Finalizar' },
      rejectButtonProps: { label: 'Voltar', severity: 'secondary', outlined: true },
      accept: () =>
        this.sessoes.finalizar(sessao.id).subscribe({
          next: (resultado) => {
            this.sessao.set(resultado.sessao);
            this.novosRecordes.set(resultado.novosRecordes);
            this.carregarRecompensas(resultado.sessao, true);
          },
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }

  /** As recompensas do motor de progressão ficam no histórico de eventos, ligadas à sessão. */
  private carregarRecompensas(sessao: Sessao, abrirDialogo: boolean): void {
    this.progressao.personagemDoUsuario(sessao.usuario.id).subscribe({
      next: (personagem) =>
        this.progressao.eventos(personagem.id).subscribe({
          next: (eventos) => {
            this.recompensas.set(eventos.filter((evento) => evento.sessaoTreinoId === sessao.id).reverse());
            this.dialogoRecompensas.set(abrirDialogo);
          },
        }),
      error: () => this.dialogoRecompensas.set(abrirDialogo),
    });
  }

  cancelarSessao(): void {
    const sessao = this.sessao()!;
    this.confirmacao.confirm({
      header: 'Cancelar treino',
      message: 'Cancelar este treino? Ele não vai contar para a progressão.',
      icon: 'pi pi-times-circle',
      acceptButtonProps: { label: 'Cancelar treino', severity: 'danger' },
      rejectButtonProps: { label: 'Voltar', severity: 'secondary', outlined: true },
      accept: () =>
        this.sessoes.cancelar(sessao.id).subscribe({
          next: (atualizada) => this.sessao.set(atualizada),
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }

  excluir(): void {
    const sessao = this.sessao()!;
    this.confirmacao.confirm({
      header: 'Excluir treino',
      message: 'Excluir este treino e todas as séries?',
      icon: 'pi pi-trash',
      acceptButtonProps: { label: 'Excluir', severity: 'danger' },
      rejectButtonProps: { label: 'Voltar', severity: 'secondary', outlined: true },
      accept: () =>
        this.sessoes.excluir(sessao.id).subscribe({
          next: () => {
            this.erros.sucesso('Treino excluído.');
            this.router.navigate(['/sessoes']);
          },
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }
}

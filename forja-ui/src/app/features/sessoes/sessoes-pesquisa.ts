import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { DatePickerModule } from 'primeng/datepicker';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TableLazyLoadEvent, TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { TooltipModule } from 'primeng/tooltip';

import { ErrorHandlerService } from '../../core/error-handler.service';
import { Exercicio, FiltroSessao, PlanoTreino, SessaoResumo, StatusSessao, Usuario } from '../../core/modelos';
import { ARTE_VAZIO } from '../../shared/arte';
import { STATUS_SESSAO } from '../../shared/rotulos';
import { CatalogoService } from '../catalogo/catalogo.service';
import { PlanoService } from '../planos/plano.service';
import { AuthService } from '../seguranca/auth.service';
import { UsuarioService } from '../usuarios/usuario.service';
import { SessaoService } from './sessao.service';

/** Pesquisa de treinos (aulas 03 e 04 do Angular: formulário de pesquisa e tabela de dados com paginação). */
@Component({
  selector: 'app-sessoes-pesquisa',
  imports: [
    FormsModule, RouterLink, DatePipe, DecimalPipe, ButtonModule, DatePickerModule, InputTextModule, SelectModule,
    TableModule, TagModule, TooltipModule,
  ],
  templateUrl: './sessoes-pesquisa.html',
})
export default class SessoesPesquisa implements OnInit {
  private readonly sessoes = inject(SessaoService);
  private readonly catalogo = inject(CatalogoService);
  private readonly planos = inject(PlanoService);
  private readonly usuarios = inject(UsuarioService);
  protected readonly auth = inject(AuthService);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly erros = inject(ErrorHandlerService);

  protected readonly arteVazio = ARTE_VAZIO;
  protected readonly status = STATUS_SESSAO;
  protected readonly opcoesStatus = Object.entries(STATUS_SESSAO).map(([value, s]) => ({ label: s.rotulo, value }));
  protected readonly acompanhaJogadores = computed(() => this.auth.temPermissao('ROLE_ACOMPANHAR_JOGADORES'));
  protected readonly podeRegistrar = computed(() => this.auth.temPermissao('ROLE_REGISTRAR_TREINO'));

  protected filtro: FiltroSessao = { pagina: 0, itensPorPagina: 10 };
  protected readonly resultado = signal<SessaoResumo[]>([]);
  protected readonly total = signal(0);
  protected readonly carregando = signal(false);
  protected readonly exercicios = signal<Exercicio[]>([]);
  protected readonly listaPlanos = signal<PlanoTreino[]>([]);
  protected readonly listaUsuarios = signal<Usuario[]>([]);

  ngOnInit(): void {
    if (!this.acompanhaJogadores()) {
      this.filtro.usuarioId = this.auth.usuarioId();
    } else {
      this.usuarios.listar().subscribe({ next: (lista) => this.listaUsuarios.set(lista), error: (e) => this.erros.handle(e) });
    }
    this.catalogo.listarExercicios().subscribe({ next: (lista) => this.exercicios.set(lista), error: (e) => this.erros.handle(e) });
    this.planos.listar(this.auth.usuarioId()!).subscribe({ next: (lista) => this.listaPlanos.set(lista), error: () => undefined });
  }

  pesquisar(pagina = 0): void {
    this.filtro.pagina = pagina;
    this.carregando.set(true);
    this.sessoes.pesquisar(this.filtro).subscribe({
      next: (resposta) => {
        this.resultado.set(resposta.content);
        this.total.set(resposta.page.totalElements);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.erros.handle(erro);
      },
    });
  }

  /** A tabela pede a página e a ordenação (lazy loading); a API faz a paginação. */
  aoMudarPagina(evento: TableLazyLoadEvent): void {
    const linhas = evento.rows ?? this.filtro.itensPorPagina;
    this.filtro.itensPorPagina = linhas;
    const campo = typeof evento.sortField === 'string' ? evento.sortField : null;
    this.filtro.ordenacao = campo ? `${campo},${evento.sortOrder === 1 ? 'asc' : 'desc'}` : null;
    this.pesquisar(Math.floor((evento.first ?? 0) / linhas));
  }

  limpar(): void {
    const usuarioId = this.acompanhaJogadores() ? null : this.auth.usuarioId();
    this.filtro = { pagina: 0, itensPorPagina: this.filtro.itensPorPagina, usuarioId };
    this.pesquisar();
  }

  confirmarExclusao(sessao: SessaoResumo): void {
    this.confirmacao.confirm({
      header: 'Excluir treino',
      message: `Excluir o treino de ${new Date(sessao.dataTreino + 'T12:00').toLocaleDateString('pt-BR')}?`,
      icon: 'pi pi-trash',
      acceptButtonProps: { label: 'Excluir', severity: 'danger' },
      rejectButtonProps: { label: 'Cancelar', severity: 'secondary', outlined: true },
      accept: () =>
        this.sessoes.excluir(sessao.id).subscribe({
          next: () => {
            this.erros.sucesso('Treino excluído.');
            this.pesquisar(this.filtro.pagina);
          },
          error: (erro) => this.erros.handle(erro),
        }),
    });
  }

  severidade(status: StatusSessao) {
    return this.status[status].severidade;
  }
}

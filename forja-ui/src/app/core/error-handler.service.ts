import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { MessageService } from 'primeng/api';

import { ErroApi } from './modelos';

/** Mostra os erros da API em toasts, usando a mensagemUsuario do formato padrão de erros da Forja API. */
@Injectable({ providedIn: 'root' })
export class ErrorHandlerService {
  private readonly mensagens = inject(MessageService);

  handle(erro: unknown): void {
    let mensagem = 'Erro ao processar a solicitação. Tente novamente.';
    if (typeof erro === 'string') {
      mensagem = erro;
    } else if (erro instanceof HttpErrorResponse) {
      const corpo = erro.error as ErroApi | null;
      if (erro.status === 0) {
        mensagem = 'Não foi possível falar com a API. Verifique se ela está rodando em localhost:8080.';
      } else if (corpo?.erros?.length) {
        mensagem = corpo.erros.map((item) => item.mensagemUsuario).join('\n');
      } else if (corpo?.detail) {
        mensagem = corpo.detail;
      } else if (erro.status === 403) {
        mensagem = 'Você não tem permissão para executar esta ação.';
      }
      console.error('Erro da API', erro);
    } else {
      console.error('Erro inesperado', erro);
    }
    this.mensagens.add({ severity: 'error', summary: 'Ops!', detail: mensagem, life: 6000 });
  }

  sucesso(mensagem: string): void {
    this.mensagens.add({ severity: 'success', summary: 'Feito', detail: mensagem, life: 3500 });
  }
}

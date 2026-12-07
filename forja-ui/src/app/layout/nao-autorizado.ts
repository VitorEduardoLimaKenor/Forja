import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';

@Component({
  selector: 'app-nao-autorizado',
  imports: [RouterLink, ButtonModule],
  template: `
    <div class="pagina vazio">
      <img src="arte/vazio.svg" alt="" />
      <h2>Acesso negado</h2>
      <p>O seu papel não tem permissão para abrir esta página.</p>
      <p-button label="Voltar para a minha forja" routerLink="/painel" />
    </div>
  `,
})
export default class NaoAutorizado {}

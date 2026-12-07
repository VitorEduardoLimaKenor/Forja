import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';

@Component({
  selector: 'app-pagina-nao-encontrada',
  imports: [RouterLink, ButtonModule],
  template: `
    <div class="pagina vazio">
      <img src="arte/vazio.svg" alt="" />
      <h2>Página não encontrada</h2>
      <p>Esta trilha ainda não foi forjada.</p>
      <p-button label="Ir para o início" routerLink="/painel" />
    </div>
  `,
})
export default class PaginaNaoEncontrada {}

/** Caminhos das artes criadas para a Forja (pasta public/arte). */
const AVATARES: Record<string, string> = {
  FORCA: 'arte/classe-forca.svg',
  HIPERTROFIA: 'arte/classe-hipertrofia.svg',
  RESISTENCIA: 'arte/classe-resistencia.svg',
  CONDICIONAMENTO: 'arte/classe-condicionamento.svg',
};

const MEDALHAS: Record<string, string> = {
  PRIMEIRO_TREINO: 'arte/conquista-primeiro-treino.svg',
  DEZ_SESSOES: 'arte/conquista-dez-sessoes.svg',
  PRIMEIRO_RECORDE: 'arte/conquista-primeiro-recorde.svg',
  SEQUENCIA_7: 'arte/conquista-sequencia-7.svg',
  VOLUME_10T: 'arte/conquista-volume-10t.svg',
};

export function avatarDaClasse(objetivo: string): string {
  return AVATARES[objetivo] ?? AVATARES['FORCA'];
}

export function iconeDoAtributo(tipo: string): string {
  return `arte/atributo-${tipo.toLowerCase()}.svg`;
}

/** Conquistas criadas pelo administrador sem arte própria usam a medalha de Primeiro passo. */
export function medalhaDaConquista(codigo: string, obtida: boolean): string {
  if (!obtida) {
    return 'arte/conquista-bloqueada.svg';
  }
  return MEDALHAS[codigo] ?? MEDALHAS['PRIMEIRO_TREINO'];
}

export const ARTE_CHEFE = 'arte/chefe-golem.svg';
export const ARTE_VAZIO = 'arte/vazio.svg';

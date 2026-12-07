/** Textos em português para os enums da API. */
export const OBJETIVOS: Record<string, { rotulo: string; classe: string; descricao: string }> = {
  FORCA: { rotulo: 'Força', classe: 'Guerreiro da Bigorna', descricao: 'Cargas altas e poucas repetições.' },
  HIPERTROFIA: { rotulo: 'Hipertrofia', classe: 'Titã de Bronze', descricao: 'Volume e músculos maiores.' },
  RESISTENCIA: { rotulo: 'Resistência', classe: 'Andarilho Incansável', descricao: 'Muitas repetições e fôlego.' },
  CONDICIONAMENTO: { rotulo: 'Condicionamento', classe: 'Monge da Chama', descricao: 'Constância e preparo geral.' },
};

export const ATRIBUTOS: Record<string, { rotulo: string; descricao: string }> = {
  FORCA: { rotulo: 'Força', descricao: 'Séries pesadas (até 6 repetições) e recordes superados' },
  RESISTENCIA: { rotulo: 'Resistência', descricao: 'Séries longas (12 ou mais repetições)' },
  VIGOR: { rotulo: 'Vigor', descricao: 'Volume total levantado' },
  DISCIPLINA: { rotulo: 'Disciplina', descricao: 'Treinos feitos e sequência mantida' },
};

export const STATUS_SESSAO: Record<string, { rotulo: string; severidade: 'success' | 'info' | 'warn' | 'danger' | 'secondary' }> = {
  EM_ANDAMENTO: { rotulo: 'Em andamento', severidade: 'warn' },
  FINALIZADA: { rotulo: 'Finalizada', severidade: 'success' },
  CANCELADA: { rotulo: 'Cancelada', severidade: 'secondary' },
};

export const TIPOS_RECORDE: Record<string, string> = {
  MAIOR_CARGA: 'Maior carga',
  MAIOR_1RM_ESTIMADO: 'Maior 1RM estimado',
  MAIOR_VOLUME_SERIE: 'Maior volume em uma série',
};

export const EQUIPAMENTOS: Record<string, string> = {
  BARRA: 'Barra',
  HALTER: 'Halter',
  MAQUINA: 'Máquina',
  CABO: 'Cabo',
  PESO_CORPORAL: 'Peso corporal',
  KETTLEBELL: 'Kettlebell',
  OUTRO: 'Outro',
};

export const TIPOS_EXERCICIO: Record<string, string> = { COMPOSTO: 'Composto', ISOLADO: 'Isolado' };

export const PAPEIS: Record<string, string> = { JOGADOR: 'Jogador', TREINADOR: 'Treinador', ADMINISTRADOR: 'Administrador' };

export const EVENTOS: Record<string, { rotulo: string; icone: string; cor: string }> = {
  EXPERIENCIA_GANHA: { rotulo: 'Experiência', icone: 'pi pi-bolt', cor: '#f26b1d' },
  NIVEL_ALCANCADO: { rotulo: 'Novo nível', icone: 'pi pi-angle-double-up', cor: '#f5b83d' },
  ATRIBUTO_EVOLUIDO: { rotulo: 'Atributo', icone: 'pi pi-chart-line', cor: '#6fcf73' },
  CONQUISTA_OBTIDA: { rotulo: 'Conquista', icone: 'pi pi-star-fill', cor: '#f5b83d' },
  MISSAO_CONCLUIDA: { rotulo: 'Missão', icone: 'pi pi-flag-fill', cor: '#64b5f6' },
  RECORDE_PESSOAL: { rotulo: 'Recorde', icone: 'pi pi-trophy', cor: '#ef5350' },
};

/** Transforma um Record em opções para p-select. */
export function opcoes(mapa: Record<string, string>): { label: string; value: string }[] {
  return Object.entries(mapa).map(([value, label]) => ({ label, value }));
}

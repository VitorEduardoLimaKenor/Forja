/** Tipos que espelham os DTOs da Forja API. */

export interface Referencia {
  id: number;
  nome: string;
}

export interface Pagina<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}

export interface ErroApi {
  title: string;
  status: number;
  detail: string;
  erros?: { campo?: string; mensagemUsuario: string; mensagemDesenvolvedor?: string }[];
}

// Usuários
export type NomePapel = 'JOGADOR' | 'TREINADOR' | 'ADMINISTRADOR';

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  ativo: boolean;
  papeis: NomePapel[];
  criadoEm: string;
}

export interface Papel {
  id: number;
  nome: NomePapel;
  descricao: string;
}

// Personagem
export type ObjetivoPessoal = 'FORCA' | 'HIPERTROFIA' | 'RESISTENCIA' | 'CONDICIONAMENTO';
export type TipoAtributo = 'FORCA' | 'RESISTENCIA' | 'VIGOR' | 'DISCIPLINA';

export interface Atributo {
  tipo: TipoAtributo;
  nivel: number;
  experiencia: number;
}

export interface Personagem {
  id: number;
  usuario: Referencia;
  nome: string;
  objetivoPrincipal: ObjetivoPessoal;
  frequenciaSemanalAlvo: number;
  nivel: number;
  experienciaTotal: number;
  sequenciaAtual: number;
  maiorSequencia: number;
  ultimoTreinoEm: string | null;
  atributos: Atributo[];
}

// Catálogo de treino
export type TipoExercicio = 'COMPOSTO' | 'ISOLADO';
export type Equipamento = 'BARRA' | 'HALTER' | 'MAQUINA' | 'CABO' | 'PESO_CORPORAL' | 'KETTLEBELL' | 'OUTRO';

export interface GrupoMuscular {
  id: number;
  nome: string;
  descricao: string | null;
}

export interface Exercicio {
  id: number;
  nome: string;
  descricao: string | null;
  grupoMuscular: Referencia;
  tipo: TipoExercicio;
  equipamento: Equipamento;
  ativo: boolean;
}

// Planos
export interface ItemPlano {
  id?: number;
  ordem?: number;
  exercicio?: Referencia;
  exercicioId?: number;
  seriesAlvo: number;
  repeticoesAlvo: number;
  descansoSegundos: number | null;
  observacao: string | null;
}

export interface PlanoTreino {
  id: number;
  usuario: Referencia;
  autor: Referencia | null;
  nome: string;
  descricao: string | null;
  ativo: boolean;
  itens: ItemPlano[];
}

// Sessões
export type StatusSessao = 'EM_ANDAMENTO' | 'FINALIZADA' | 'CANCELADA';
export type TipoSerie = 'AQUECIMENTO' | 'TRABALHO';
export type TipoRecorde = 'MAIOR_CARGA' | 'MAIOR_1RM_ESTIMADO' | 'MAIOR_VOLUME_SERIE';

export interface SessaoResumo {
  id: number;
  usuario: Referencia;
  planoTreino: Referencia | null;
  status: StatusSessao;
  dataTreino: string;
  iniciadaEm: string;
  finalizadaEm: string | null;
  volumeTotalKg: number;
}

export interface Serie {
  id: number;
  ordem: number;
  exercicio: Referencia;
  tipo: TipoSerie;
  repeticoes: number;
  cargaKg: number;
  rpe: number | null;
  rir: number | null;
  volumeKg: number;
  umRmEstimadoKg: number;
}

export interface Sessao extends SessaoResumo {
  observacoes: string | null;
  series: Serie[];
}

export interface Recorde {
  id: number;
  exercicio: Referencia;
  tipo: TipoRecorde;
  valor: number;
  serieId: number;
  alcancadoEm: string;
}

export interface Finalizacao {
  sessao: Sessao;
  novosRecordes: Recorde[];
  jaEstavaFinalizada: boolean;
}

export interface FiltroSessao {
  usuarioId?: number | null;
  status?: StatusSessao | null;
  planoTreinoId?: number | null;
  exercicioId?: number | null;
  dataTreinoDe?: Date | null;
  dataTreinoAte?: Date | null;
  observacoes?: string | null;
  pagina: number;
  itensPorPagina: number;
  ordenacao?: string | null;
}

// Progressão
export interface Recompensa {
  id: number;
  nome: string;
  descricao: string | null;
  experiencia: number;
  tipoAtributo: TipoAtributo | null;
  pontosAtributo: number;
}

export interface Conquista {
  id: number;
  codigo: string;
  nome: string;
  descricao: string;
  regra: string;
  recompensa: Recompensa | null;
}

export interface ConquistaObtida {
  conquistaId: number;
  codigo: string;
  nome: string;
  obtidaEm: string;
}

export interface Objetivo {
  id: number;
  descricao: string;
  metrica: string;
  exercicio: Referencia | null;
  valorAlvo: number;
  valorAtual: number;
  concluido: boolean;
}

export interface Missao {
  id: number;
  titulo: string;
  descricao: string | null;
  tipo: 'SEMANAL' | 'DESAFIO' | 'CHEFE';
  status: 'ATIVA' | 'CONCLUIDA' | 'FALHADA' | 'EXPIRADA';
  iniciaEm: string;
  prazoEm: string;
  concluidaEm: string | null;
  recompensa: Referencia | null;
  nomeChefe: string | null;
  vidaTotalChefe: number | null;
  vidaRestanteChefe: number | null;
  objetivos: Objetivo[];
}

export type TipoEvento =
  | 'EXPERIENCIA_GANHA'
  | 'NIVEL_ALCANCADO'
  | 'ATRIBUTO_EVOLUIDO'
  | 'CONQUISTA_OBTIDA'
  | 'MISSAO_CONCLUIDA'
  | 'RECORDE_PESSOAL';

export interface EventoProgressao {
  id: number;
  tipo: TipoEvento;
  regra: string;
  descricao: string;
  experiencia: number;
  sessaoTreinoId: number | null;
  missaoId: number | null;
  conquistaId: number | null;
  ocorridoEm: string;
}

/** Experiência total necessária para o nível (mesma fórmula de Personagem.experienciaParaNivel). */
export function experienciaParaNivel(nivel: number): number {
  return 50 * nivel * (nivel - 1);
}

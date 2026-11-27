/**
 * Contratos de tipos do VacinAI (F0). Fonte única para todas as frentes.
 * Mudança aqui = combinar com o time antes (afeta ingestão, RAG e as duas UIs).
 *
 * Páginas são SEMPRE a numeração impressa no manual (não a do PDF).
 */

export const DOCUMENTO_MANUAL = {
  id: "manual-normas-vacinacao",
  versao: "2024-2ed-rev",
  titulo: "Manual de Normas e Procedimentos para Vacinação",
} as const;

/** Referência ao manual: seção + página impressa. */
export interface Citacao {
  /** Ex.: "12.2.12", "Quadro 9", "Apêndice B" */
  secao: string;
  /** Página impressa inicial */
  pagina: number;
  /** Página impressa final, quando o trecho cruza páginas */
  paginaFim?: number;
  /** Texto original do manual que sustenta a afirmação (abre na folha lateral) */
  trecho?: string;
  /** id do chunk de origem, quando veio do RAG */
  chunkId?: string;
}

// ---------- Ficha da vacina (P0-1, determinística) ----------

/** Ordem de exibição = ordem deste array (design system §3.3). */
export const CAMPOS_FICHA = [
  "indicacao",
  "idadeMinima",
  "esquema",
  "contraindicacoes",
  "precaucoes",
  "via",
  "conservacao",
  "preparo",
  "simultaneidade",
  "aposAdministracao",
  "apresentacao",
  "composicao",
] as const;
export type CampoFicha = (typeof CAMPOS_FICHA)[number];

export const ROTULO_CAMPO: Record<CampoFicha, string> = {
  indicacao: "Indicação",
  idadeMinima: "Idade mínima",
  esquema: "Esquema, dose e volume",
  contraindicacoes: "Contraindicações",
  precaucoes: "Precauções",
  via: "Via de administração",
  conservacao: "Conservação",
  preparo: "Preparo",
  simultaneidade: "Simultaneidade",
  aposAdministracao: "Após a administração",
  apresentacao: "Apresentação",
  composicao: "Composição",
};

/** Campo ausente no manual = { consta: false }. Nunca string vazia, nunca texto gerado por IA. */
export type CampoValor =
  | { consta: true; texto: string; citacao: Citacao }
  | { consta: false };

export type Publico = "crianca" | "adolescente" | "adulto" | "gestante" | "idoso";

export interface FichaVacina {
  /** kebab-case estável, usado na URL: /vacinas/[slug] */
  slug: string;
  /** Nome por extenso, como no título da seção do manual */
  nome: string;
  sigla?: string;
  /** Nomes populares, doenças e variações para a busca ("sarampo", "SCR", "tríplice") */
  apelidos: string[];
  publicos: Publico[];
  /** Seção do manual, ex.: "12.2.12" */
  secao: string;
  paginaIni: number;
  paginaFim: number;
  campos: Record<CampoFicha, CampoValor>;
  documentoId: string;
  versao: string;
}

// ---------- Chunks do manual (RAG) ----------

/** Linha da tabela `chunks` (supabase/migrations/0001_init.sql) e item de data/chunks.json. */
export interface ChunkManual {
  id: string;
  documento_id: string;
  versao: string;
  secao_id: string;
  secao_titulo: string;
  pagina_ini: number;
  pagina_fim: number;
  vacina_slug: string | null;
  campo: CampoFicha | null;
  texto: string;
}

// ---------- Pergunta livre (P0-2 / P0-3) ----------

export type Confianca = "alta" | "media" | "baixa";

/** Contrato JSON devolvido pelo modelo e validado no servidor. */
export interface RespostaRAG {
  resposta: string;
  citacoes: Citacao[];
  consta_no_manual: boolean;
  confianca: Confianca;
}

// ---------- Modo Paciente (P0-4 / P0-5) ----------

export const NIVEIS_LINGUAGEM = ["bem-simples", "simples", "completo"] as const;
export type NivelLinguagem = (typeof NIVEIS_LINGUAGEM)[number];

export const ROTULO_NIVEL: Record<NivelLinguagem, string> = {
  "bem-simples": "Bem simples",
  simples: "Simples",
  completo: "Completo",
};

/** Biblioteca fechada (design system §4). A IA só escolhe desta lista. */
export const PICTOGRAMAS = [
  "local-braco",
  "local-coxa",
  "gota-oral",
  "febre",
  "dor-local",
  "inchaco",
  "alarme",
  "falta-ar",
  "desmaio",
  "retorno",
  "calendario",
  "gestante",
  "alergia",
  "aguardar",
] as const;
export type PictogramaId = (typeof PICTOGRAMAS)[number];

export interface BlocoPaciente {
  pictograma: PictogramaId | null;
  texto: string;
}

export interface TelaPaciente {
  nivel: NivelLinguagem;
  titulo: string;
  blocos: BlocoPaciente[];
  /** Páginas impressas para o rodapé "Fonte: Manual do Ministério da Saúde, p. X" */
  paginasFonte: number[];
}

/** O que o profissional mandou para a tela do paciente. */
export type FontePaciente =
  | { tipo: "ficha"; slug: string }
  | { tipo: "resposta"; pergunta: string; resposta: RespostaRAG };

export interface CartaoPosVacina {
  vacinaSlug: string;
  /** null = manual não detalha → UI mostra "Pergunte ao profissional que aplicou a vacina" */
  normal: BlocoPaciente[] | null;
  alarme: BlocoPaciente[];
  /** Preenchida pelo profissional ou pela carteira; nunca pela IA */
  proximaDose: { rotulo: string; data?: string } | null;
  paginasFonte: number[];
}

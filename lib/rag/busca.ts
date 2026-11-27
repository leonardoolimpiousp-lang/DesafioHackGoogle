/**
 * Busca híbrida sobre o manual.
 * - Com Gemini + Supabase: embedding da pergunta + RPC `match_chunks_hybrid` (cosseno + ts_rank, RRF no banco).
 * - Sem eles (ou VACINAI_MOCK=1): BM25 local sobre data/chunks.json.
 * Nos dois casos, a lista é fundida por RRF com um "boost" dos trechos da vacina citada na pergunta
 * (nome, sigla ou apelido das fichas), porque siglas como "SCR" e "VFA" falham só com embedding.
 */
import chunksJson from "@/data/chunks.json";
import { listarFichas } from "@/lib/fichas";
import type { ChunkManual } from "@/lib/types";
import { buscaHibridaAtiva, config } from "./config";
import { classificarErro } from "./erros";
import { gerarEmbeddingConsulta } from "./gemini";
import { normalizar, tokenizar } from "./normalizar";
import { obterSupabaseAnon } from "./supabase";

export interface TrechoRecuperado {
  chunk: ChunkManual;
  /** Score RRF após a fusão (só para ordenar). */
  score: number;
  /** Evidência usada no limiar: cobertura IDF (local) ou similaridade de cosseno (híbrida). */
  evidencia: number;
}

export interface ResultadoBusca {
  trechos: TrechoRecuperado[];
  /** false = abaixo do limiar de relevância → recusa sem chamar o modelo. */
  relevante: boolean;
  modo: "hibrida" | "local";
  melhorEvidencia: number;
  limiar: number;
  /** slugs de vacinas reconhecidas na pergunta */
  vacinas: string[];
}

export interface OpcoesBusca {
  k?: number;
  /** Limiar de relevância (sobrescreve o da configuração do modo). */
  limiar?: number;
  /** Corpus alternativo (testes). Força a busca local. */
  chunks?: ChunkManual[];
}

const RRF_K = 60;

// ---------- Vacinas citadas na pergunta ----------

const SIGLAS_FICHAS: ReadonlySet<string> = new Set(
  listarFichas()
    .map((f) => (f.sigla ? normalizar(f.sigla) : ""))
    .filter(Boolean),
);

/** Tokens genéricos que não identificam uma vacina sozinhos. */
const GENERICOS: ReadonlySet<string> = new Set(
  tokenizar("vacina vacinas contra dose doses adulto adulta infantil oral injetável atenuada inativada"),
);

interface PadraoVacina {
  slug: string;
  frases: string[][];
}

let padroesVacina: PadraoVacina[] | null = null;

function obterPadroesVacina(): PadraoVacina[] {
  if (padroesVacina) return padroesVacina;
  padroesVacina = listarFichas().map((f) => {
    const nomes = [f.nome, f.slug.replace(/-/g, " "), ...(f.sigla ? [f.sigla] : []), ...f.apelidos];
    const frases = nomes
      .map((n) => tokenizar(n, SIGLAS_FICHAS).filter((t) => !GENERICOS.has(t)))
      .filter((toks) => toks.length > 0);
    return { slug: f.slug, frases };
  });
  return padroesVacina;
}

/** Slugs das vacinas citadas e os tokens da pergunta que as identificaram. */
export function detectarVacinas(pergunta: string): { slugs: string[]; tokens: Set<string> } {
  const toks = new Set(tokenizar(pergunta, SIGLAS_FICHAS));
  const slugs: string[] = [];
  const tokens = new Set<string>();
  for (const p of obterPadroesVacina()) {
    const casadas = p.frases.filter((frase) => frase.every((t) => toks.has(t)));
    if (casadas.length > 0) {
      slugs.push(p.slug);
      for (const frase of casadas) for (const t of frase) tokens.add(t);
    }
  }
  return { slugs, tokens };
}

// ---------- BM25 local ----------

interface IndiceBM25 {
  chunks: ChunkManual[];
  tfs: Map<string, number>[];
  tamanhos: number[];
  df: Map<string, number>;
  mediaTamanho: number;
}

function construirIndice(chunks: ChunkManual[]): IndiceBM25 {
  const tfs: Map<string, number>[] = [];
  const tamanhos: number[] = [];
  const df = new Map<string, number>();
  for (const c of chunks) {
    const toks = tokenizar(`${c.secao_id} ${c.secao_titulo} ${c.texto}`, SIGLAS_FICHAS);
    const tf = new Map<string, number>();
    for (const t of toks) tf.set(t, (tf.get(t) ?? 0) + 1);
    for (const t of tf.keys()) df.set(t, (df.get(t) ?? 0) + 1);
    tfs.push(tf);
    tamanhos.push(toks.length);
  }
  const mediaTamanho = tamanhos.reduce((a, b) => a + b, 0) / Math.max(1, tamanhos.length);
  return { chunks, tfs, tamanhos, df, mediaTamanho };
}

let indicePadrao: IndiceBM25 | null = null;
function obterIndice(chunks?: ChunkManual[]): IndiceBM25 {
  if (chunks) return construirIndice(chunks);
  if (!indicePadrao) indicePadrao = construirIndice(chunksJson as ChunkManual[]);
  return indicePadrao;
}

function idf(indice: IndiceBM25, termo: string): number {
  const n = indice.chunks.length;
  const d = indice.df.get(termo) ?? 0;
  return Math.log(1 + (n - d + 0.5) / (d + 0.5));
}

/**
 * Relevância: evidência acima do limiar OU a pergunta cita uma vacina das fichas e há trecho dela no top-k.
 * (Palavras coloquiais ausentes do manual, como "juntas" ou "bebê", derrubam a cobertura IDF mesmo
 * quando a pergunta é sobre uma vacina do manual.)
 */
function avaliarRelevancia(trechos: TrechoRecuperado[], melhorEvidencia: number, limiar: number, slugs: string[]): boolean {
  if (trechos.length === 0) return false;
  if (melhorEvidencia >= limiar) return true;
  return trechos.some((t) => t.chunk.vacina_slug !== null && slugs.includes(t.chunk.vacina_slug));
}

/** Ranking por RRF de várias listas ordenadas de índices. */
function fundirRRF(listas: number[][]): Map<number, number> {
  const scores = new Map<number, number>();
  for (const lista of listas) {
    lista.forEach((idx, pos) => scores.set(idx, (scores.get(idx) ?? 0) + 1 / (RRF_K + pos + 1)));
  }
  return scores;
}

function buscarLocal(pergunta: string, k: number, limiar: number, chunks?: ChunkManual[]): ResultadoBusca {
  const indice = obterIndice(chunks);
  const termos = [...new Set(tokenizar(pergunta, SIGLAS_FICHAS))];
  const { slugs, tokens: tokensVacina } = detectarVacinas(pergunta);
  const k1 = 1.2;
  const b = 0.75;

  const massaTotal = termos.reduce((s, t) => s + idf(indice, t), 0);
  const bm25: number[] = [];
  const cobertura: number[] = [];
  indice.chunks.forEach((c, i) => {
    const tf = indice.tfs[i]!;
    const tam = indice.tamanhos[i]!;
    const daVacina = c.vacina_slug !== null && slugs.includes(c.vacina_slug);
    let score = 0;
    let coberto = 0;
    for (const t of termos) {
      const f = tf.get(t) ?? 0;
      const w = idf(indice, t);
      if (f > 0) {
        score += (w * (f * (k1 + 1))) / (f + k1 * (1 - b + (b * tam) / Math.max(1, indice.mediaTamanho)));
        coberto += w;
      } else if (daVacina && tokensVacina.has(t)) {
        // O trecho é da vacina citada mesmo sem repetir o apelido no texto.
        coberto += w;
      }
    }
    bm25.push(score);
    cobertura.push(massaTotal > 0 ? coberto / massaTotal : 0);
  });

  const porScore = (a: number, b2: number) => bm25[b2]! - bm25[a]! || a - b2;
  const listaLexica = indice.chunks.map((_, i) => i).filter((i) => bm25[i]! > 0).sort(porScore);
  const listaVacina = indice.chunks
    .map((_, i) => i)
    .filter((i) => {
      const s = indice.chunks[i]!.vacina_slug;
      return s !== null && slugs.includes(s);
    })
    .sort(porScore);

  const fundido = fundirRRF([listaLexica, listaVacina]);
  const trechos = [...fundido.entries()]
    .sort((a, b2) => b2[1] - a[1] || a[0] - b2[0])
    .slice(0, k)
    .map(([i, score]) => ({ chunk: indice.chunks[i]!, score, evidencia: cobertura[i]! }));

  const melhorEvidencia = trechos.reduce((m, t) => Math.max(m, t.evidencia), 0);
  return {
    trechos,
    relevante: avaliarRelevancia(trechos, melhorEvidencia, limiar, slugs),
    modo: "local",
    melhorEvidencia,
    limiar,
    vacinas: slugs,
  };
}

// ---------- Busca híbrida (Supabase) ----------

interface LinhaRPC extends ChunkManual {
  similaridade: number | null;
  rank_texto: number | null;
  score: number;
}

async function buscarHibrida(pergunta: string, k: number, limiar: number): Promise<ResultadoBusca> {
  const supabase = obterSupabaseAnon();
  if (!supabase) throw new Error("Supabase não configurado");
  const embedding = await gerarEmbeddingConsulta(pergunta);
  const { data, error } = await supabase
    .rpc("match_chunks_hybrid", {
      query_embedding: embedding,
      query_text: pergunta,
      match_count: config.candidatos(),
    })
    .abortSignal(AbortSignal.timeout(config.timeoutBancoMs()));
  if (error) throw classificarErro(error);
  const linhas = (data ?? []) as LinhaRPC[];
  const { slugs } = detectarVacinas(pergunta);

  // A RPC já devolve em ordem de RRF (vetor + texto); fundimos com o boost por vacina.
  const listaBanco = linhas.map((_, i) => i);
  const listaVacina = listaBanco.filter((i) => {
    const s = linhas[i]!.vacina_slug;
    return s !== null && slugs.includes(s);
  });
  const fundido = fundirRRF([listaBanco, listaVacina]);
  const trechos = [...fundido.entries()]
    .sort((a, b) => b[1] - a[1] || a[0] - b[0])
    .slice(0, k)
    .map(([i, score]) => {
      const { similaridade, rank_texto: _r, score: _s, ...chunk } = linhas[i]!;
      return { chunk: chunk as ChunkManual, score, evidencia: similaridade ?? 0 };
    });
  const melhorEvidencia = linhas.reduce((m, l) => Math.max(m, l.similaridade ?? 0), 0);
  return {
    trechos,
    relevante: avaliarRelevancia(trechos, melhorEvidencia, limiar, slugs),
    modo: "hibrida",
    melhorEvidencia,
    limiar,
    vacinas: slugs,
  };
}

/**
 * Busca os top-k trechos para a pergunta.
 * Se a busca híbrida falhar (rede, banco), cai para a busca local e registra no log.
 */
export async function buscar(pergunta: string, opcoes: OpcoesBusca = {}): Promise<ResultadoBusca> {
  const k = opcoes.k ?? config.k();
  if (!opcoes.chunks && buscaHibridaAtiva()) {
    try {
      return await buscarHibrida(pergunta, k, opcoes.limiar ?? config.limiarSimilaridade());
    } catch (e) {
      const erro = classificarErro(e);
      console.warn(JSON.stringify({ evento: "busca_hibrida_falhou", codigo: erro.codigo, detalhe: erro.message }));
    }
  }
  return buscarLocal(pergunta, k, opcoes.limiar ?? config.limiarCobertura(), opcoes.chunks);
}

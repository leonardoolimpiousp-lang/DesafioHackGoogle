/**
 * Validador de citações: só passa citação que casa com um trecho efetivamente recuperado.
 * Regra: mesma seção (ou seção/subseção uma da outra) E página dentro de [pagina_ini, pagina_fim] do trecho.
 * Sem citação válida, ou consta_no_manual=false → recusa.
 */
import type { ChunkManual, Citacao, RespostaRAG } from "@/lib/types";
import { normalizar } from "./normalizar";
import { respostaRecusa } from "./recusa";

export interface RespostaValidada {
  resposta: RespostaRAG;
  /** Citações válidas com o texto original (para o chip abrir a folha lateral). */
  trechos: Citacao[];
  /** Quantas citações do modelo foram descartadas. */
  descartadas: number;
}

/** "§ 12.2.12", "Seção 12.2.12." e "12.2.12" viram "12.2.12"; "Quadro 9" vira "quadro 9". */
export function normalizarSecao(secao: string): string {
  return normalizar(secao)
    .replace(/§/g, " ")
    .replace(/\b(secao|subsecao|item|capitulo|cap)\b\.?/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .replace(/[.\s]+$/, "");
}

/** Igual, ou uma é subseção da outra (prefixo seguido de ponto): "12.2.12" ~ "12.2.12.3". */
export function secaoCasa(citada: string, doTrecho: string): boolean {
  const a = normalizarSecao(citada);
  const b = normalizarSecao(doTrecho);
  if (!a || !b) return false;
  return a === b || a.startsWith(`${b}.`) || b.startsWith(`${a}.`);
}

function encontrarTrecho(c: Citacao, chunks: ChunkManual[]): ChunkManual | undefined {
  return chunks.find(
    (ch) => secaoCasa(c.secao, ch.secao_id) && c.pagina >= ch.pagina_ini && c.pagina <= ch.pagina_fim,
  );
}

export function validarResposta(bruta: RespostaRAG, chunks: ChunkManual[]): RespostaValidada {
  if (!bruta.consta_no_manual || bruta.resposta.trim() === "") {
    return { resposta: respostaRecusa(), trechos: [], descartadas: bruta.citacoes.length };
  }

  const validas: Citacao[] = [];
  const vistas = new Set<string>();
  for (const c of bruta.citacoes) {
    const ch = encontrarTrecho(c, chunks);
    if (!ch) continue;
    // Se o modelo citou a seção-mãe, usa a do trecho (mais específica e verificável).
    const secao = normalizarSecao(c.secao).length < normalizarSecao(ch.secao_id).length ? ch.secao_id : c.secao.trim();
    const paginaFim =
      c.paginaFim !== undefined && c.paginaFim > c.pagina && c.paginaFim <= ch.pagina_fim ? c.paginaFim : undefined;
    const chave = `${normalizarSecao(secao)}|${c.pagina}|${paginaFim ?? ""}`;
    if (vistas.has(chave)) continue;
    vistas.add(chave);
    validas.push({
      secao,
      pagina: c.pagina,
      ...(paginaFim !== undefined ? { paginaFim } : {}),
      trecho: ch.texto,
      chunkId: ch.id,
    });
  }

  const descartadas = bruta.citacoes.length - validas.length;
  if (validas.length === 0) {
    return { resposta: respostaRecusa(), trechos: [], descartadas };
  }
  return {
    resposta: {
      resposta: bruta.resposta.trim(),
      citacoes: validas,
      consta_no_manual: true,
      confianca: bruta.confianca,
    },
    trechos: validas,
    descartadas,
  };
}

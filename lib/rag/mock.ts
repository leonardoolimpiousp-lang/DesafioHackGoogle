/**
 * Resposta extrativa sem LLM (modo mock): frases do melhor trecho recuperado, com a citação real dele.
 */
import type { RespostaRAG } from "@/lib/types";
import type { TrechoRecuperado } from "./busca";
import { dividirFrases, tokenizar } from "./normalizar";
import { respostaRecusa } from "./recusa";

const MAX_FRASES = 3;

export function respostaExtrativa(pergunta: string, trechos: TrechoRecuperado[]): RespostaRAG {
  const melhor = trechos[0]?.chunk;
  if (!melhor) return respostaRecusa();

  const termos = new Set(tokenizar(pergunta));
  const frases = dividirFrases(melhor.texto);
  if (frases.length === 0) return respostaRecusa();

  // Frases com mais termos da pergunta, mantendo a ordem original do manual.
  const escolhidas = frases
    .map((f, i) => ({ f, i, s: tokenizar(f).filter((t) => termos.has(t)).length }))
    .sort((a, b) => b.s - a.s || a.i - b.i)
    .slice(0, MAX_FRASES)
    .sort((a, b) => a.i - b.i)
    .map((x) => x.f);

  return {
    resposta: escolhidas.join(" "),
    citacoes: [
      {
        secao: melhor.secao_id,
        pagina: melhor.pagina_ini,
        ...(melhor.pagina_fim > melhor.pagina_ini ? { paginaFim: melhor.pagina_fim } : {}),
      },
    ],
    consta_no_manual: true,
    confianca: "media",
  };
}

/**
 * Pipeline da pergunta livre: busca → (limiar) → Gemini ou extrativo → validador de citação.
 * Usado pela rota /api/perguntar e pelo eval (sem HTTP).
 */
import type { Citacao, RespostaRAG } from "@/lib/types";
import { buscar, type ResultadoBusca } from "./busca";
import { modoMock } from "./config";
import { gerarRespostaRAG } from "./gemini";
import { respostaExtrativa } from "./mock";
import { PROMPT_SISTEMA_PROFISSIONAL, montarMensagemUsuario } from "./prompt";
import { respostaRecusa } from "./recusa";
import { validarResposta } from "./validador";

export interface ResultadoPergunta {
  resposta: RespostaRAG;
  trechos: Citacao[];
  meta: {
    geracao: "gemini" | "extrativa" | "nenhuma";
    busca: ResultadoBusca["modo"];
    relevante: boolean;
    melhorEvidencia: number;
    recuperados: number;
    descartadas: number;
    latenciaMs: number;
  };
}

export async function responderPergunta(pergunta: string): Promise<ResultadoPergunta> {
  const inicio = performance.now();
  const busca = await buscar(pergunta);
  const metaBase = {
    busca: busca.modo,
    relevante: busca.relevante,
    melhorEvidencia: Number(busca.melhorEvidencia.toFixed(3)),
    recuperados: busca.trechos.length,
  };

  if (!busca.relevante) {
    return {
      resposta: respostaRecusa(),
      trechos: [],
      meta: { ...metaBase, geracao: "nenhuma", descartadas: 0, latenciaMs: performance.now() - inicio },
    };
  }

  const chunks = busca.trechos.map((t) => t.chunk);
  const mock = modoMock();
  const bruta = mock
    ? respostaExtrativa(pergunta, busca.trechos)
    : await gerarRespostaRAG(PROMPT_SISTEMA_PROFISSIONAL, montarMensagemUsuario(pergunta, chunks));
  const validada = validarResposta(bruta, chunks);

  return {
    resposta: validada.resposta,
    trechos: validada.trechos,
    meta: {
      ...metaBase,
      geracao: mock ? "extrativa" : "gemini",
      descartadas: validada.descartadas,
      latenciaMs: performance.now() - inicio,
    },
  };
}

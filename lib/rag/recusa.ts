/**
 * Recusa honesta (P0-3). Mensagem fixa: nunca traz número de dose, idade ou intervalo.
 */
import type { RespostaRAG } from "@/lib/types";

export const MENSAGEM_RECUSA =
  "O manual não traz essa informação. Consulte o Calendário Nacional de Vacinação vigente, " +
  "as notas técnicas do Programa Nacional de Imunizações (PNI) e a coordenação de imunização " +
  "do seu município ou estado.";

export function respostaRecusa(): RespostaRAG {
  return {
    resposta: MENSAGEM_RECUSA,
    citacoes: [],
    consta_no_manual: false,
    confianca: "baixa",
  };
}

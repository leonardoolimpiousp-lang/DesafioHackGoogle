/**
 * Contratos das rotas de API (F0). Servidor (frente RAG) e clientes (frentes UI) seguem isto.
 */
import type { Citacao, FontePaciente, NivelLinguagem, RespostaRAG, TelaPaciente } from "./types";

// ---------- POST /api/perguntar ----------
export interface PerguntarRequest {
  pergunta: string;
}

/**
 * Resposta em streaming: NDJSON (uma linha JSON por evento), content-type application/x-ndjson.
 * - "status": texto para a região aria-live ("Consultando o manual…").
 * - "delta": pedaço provisório do texto da resposta. A UI pode mostrar como provisório.
 * - "final": SEMPRE o último evento de sucesso. É a verdade: já passou pelo validador de citação.
 *   Se consta_no_manual=false, a UI mostra o aviso "O manual não traz essa informação" e descarta deltas.
 *   `trechos` traz o texto original de cada citação (para o chip abrir a folha lateral).
 * - "erro": falha; a UI mostra mensagem e "Tentar de novo".
 */
export type PerguntarEvento =
  | { type: "status"; mensagem: string }
  | { type: "delta"; texto: string }
  | { type: "final"; resposta: RespostaRAG; trechos: Citacao[] }
  | { type: "erro"; mensagem: string; codigo: "sem_conexao" | "limite" | "interno" | "entrada_invalida" };

// ---------- POST /api/paciente ----------
export interface PacienteRequest {
  fonte: FontePaciente;
  nivel: NivelLinguagem;
}
export type PacienteResponse = { ok: true; tela: TelaPaciente } | { ok: false; mensagem: string };

// ---------- POST /api/feedback (P1-2) ----------
export interface FeedbackRequest {
  util: boolean;
  motivo?: string;
  /** Hash da pergunta, nunca o texto com dados pessoais */
  perguntaHash?: string;
}
// Resposta: 204 sem corpo, ou 400.

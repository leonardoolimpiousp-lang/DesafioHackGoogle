/**
 * Validação de entrada (zod) das rotas, espelhando lib/contracts.ts.
 */
import { z } from "zod";
import { NIVEIS_LINGUAGEM } from "@/lib/types";

export const PerguntarRequestSchema = z.object({
  pergunta: z.string().trim().min(1).max(500),
});

const CitacaoSchema = z.object({
  secao: z.string().trim().min(1).max(60),
  pagina: z.number().int().positive().max(2000),
  paginaFim: z.number().int().positive().max(2000).optional(),
  trecho: z.string().max(20000).optional(),
  chunkId: z.string().max(200).optional(),
});

const RespostaRAGSchema = z.object({
  resposta: z.string().trim().min(1).max(4000),
  citacoes: z.array(CitacaoSchema).max(20),
  consta_no_manual: z.boolean(),
  confianca: z.enum(["alta", "media", "baixa"]),
});

export const PacienteRequestSchema = z.object({
  fonte: z.discriminatedUnion("tipo", [
    z.object({ tipo: z.literal("ficha"), slug: z.string().trim().min(1).max(100) }),
    z.object({ tipo: z.literal("resposta"), pergunta: z.string().trim().min(1).max(500), resposta: RespostaRAGSchema }),
  ]),
  nivel: z.enum(NIVEIS_LINGUAGEM),
});

export const FeedbackRequestSchema = z.object({
  util: z.boolean(),
  motivo: z.string().trim().max(500).optional(),
  /** Hash da pergunta (hex/base64url), nunca o texto. */
  perguntaHash: z
    .string()
    .regex(/^[A-Za-z0-9_-]{8,128}$/)
    .optional(),
});

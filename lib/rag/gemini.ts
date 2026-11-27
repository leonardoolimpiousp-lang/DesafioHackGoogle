/**
 * Cliente Gemini (só no servidor). Chave em GEMINI_API_KEY; modelos em GEMINI_MODEL e GEMINI_EMBEDDING_MODEL.
 * Saída estruturada via responseSchema + validação zod no nosso lado (o modelo nunca é confiável sozinho).
 */
import { GoogleGenAI, Type, type Schema } from "@google/genai";
import { z } from "zod";
import type { RespostaRAG } from "@/lib/types";
import { config } from "./config";
import { ErroRAG, classificarErro } from "./erros";

let cliente: GoogleGenAI | null = null;

function obterCliente(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) throw new ErroRAG("interno", { mensagem: "GEMINI_API_KEY ausente." });
  if (!cliente) cliente = new GoogleGenAI({ apiKey });
  return cliente;
}

/** Embedding da pergunta (task type de consulta), na dimensão da tabela `chunks` (768). */
export async function gerarEmbeddingConsulta(texto: string): Promise<number[]> {
  const ms = config.timeoutEmbeddingMs();
  try {
    const r = await obterCliente().models.embedContent({
      model: config.modeloEmbedding(),
      contents: texto,
      config: {
        taskType: "RETRIEVAL_QUERY",
        outputDimensionality: config.dimensaoEmbedding(),
        httpOptions: { timeout: ms },
        abortSignal: AbortSignal.timeout(ms),
      },
    });
    const valores = r.embeddings?.[0]?.values;
    if (!valores || valores.length !== config.dimensaoEmbedding()) {
      throw new ErroRAG("interno", { mensagem: "Embedding vazio ou com dimensão inesperada." });
    }
    return valores;
  } catch (e) {
    throw classificarErro(e);
  }
}

/** Chamada genérica com saída JSON validada por zod. */
export async function gerarJson<T>(opcoes: {
  sistema: string;
  usuario: string;
  schemaResposta: Schema;
  validador: z.ZodType<T>;
  temperatura?: number;
  timeoutMs?: number;
}): Promise<T> {
  const ms = opcoes.timeoutMs ?? config.timeoutGeracaoMs();
  let texto: string | undefined;
  try {
    const r = await obterCliente().models.generateContent({
      model: config.modelo(),
      contents: [{ role: "user", parts: [{ text: opcoes.usuario }] }],
      config: {
        systemInstruction: opcoes.sistema,
        temperature: opcoes.temperatura ?? 0.1,
        responseMimeType: "application/json",
        responseSchema: opcoes.schemaResposta,
        httpOptions: { timeout: ms },
        abortSignal: AbortSignal.timeout(ms),
      },
    });
    texto = r.text;
  } catch (e) {
    throw classificarErro(e);
  }
  if (!texto) throw new ErroRAG("interno", { mensagem: "Resposta vazia do modelo." });
  let json: unknown;
  try {
    json = JSON.parse(texto);
  } catch (e) {
    throw new ErroRAG("interno", { mensagem: "Modelo devolveu JSON inválido.", cause: e });
  }
  const parsed = opcoes.validador.safeParse(json);
  if (!parsed.success) {
    throw new ErroRAG("interno", { mensagem: "JSON do modelo fora do contrato.", cause: parsed.error });
  }
  return parsed.data;
}

// ---------- Contrato RespostaRAG ----------

const SCHEMA_RESPOSTA_RAG: Schema = {
  type: Type.OBJECT,
  properties: {
    resposta: { type: Type.STRING, description: "Resposta direta em português, só com base no CONTEXTO." },
    citacoes: {
      type: Type.ARRAY,
      items: {
        type: Type.OBJECT,
        properties: {
          secao: { type: Type.STRING, description: "Seção exatamente como no cabeçalho do trecho, ex.: 12.2.12" },
          pagina: { type: Type.INTEGER, description: "Página impressa dentro do intervalo do trecho" },
          paginaFim: { type: Type.INTEGER, nullable: true },
        },
        required: ["secao", "pagina"],
        propertyOrdering: ["secao", "pagina", "paginaFim"],
      },
    },
    consta_no_manual: { type: Type.BOOLEAN },
    confianca: { type: Type.STRING, enum: ["alta", "media", "baixa"] },
  },
  required: ["resposta", "citacoes", "consta_no_manual", "confianca"],
  propertyOrdering: ["resposta", "citacoes", "consta_no_manual", "confianca"],
};

const ValidadorRespostaRAG = z.object({
  resposta: z.string().max(4000),
  citacoes: z
    .array(
      z.object({
        secao: z.string().min(1).max(60),
        pagina: z.number().int().positive(),
        paginaFim: z.number().int().positive().nullish(),
      }),
    )
    .max(12),
  consta_no_manual: z.boolean(),
  confianca: z.enum(["alta", "media", "baixa"]),
});

export async function gerarRespostaRAG(sistema: string, usuario: string): Promise<RespostaRAG> {
  const bruta = await gerarJson({
    sistema,
    usuario,
    schemaResposta: SCHEMA_RESPOSTA_RAG,
    validador: ValidadorRespostaRAG,
  });
  return {
    resposta: bruta.resposta,
    consta_no_manual: bruta.consta_no_manual,
    confianca: bruta.confianca,
    citacoes: bruta.citacoes.map((c) => ({
      secao: c.secao,
      pagina: c.pagina,
      ...(c.paginaFim ? { paginaFim: c.paginaFim } : {}),
    })),
  };
}

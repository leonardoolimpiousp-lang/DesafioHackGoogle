/**
 * Configuração do RAG lida das variáveis de ambiente (só no servidor).
 * Funções (e não constantes) para que testes e o eval possam trocar o ambiente em tempo de execução.
 */

function numeroEnv(nome: string, padrao: number): number {
  const bruto = process.env[nome];
  if (bruto === undefined || bruto.trim() === "") return padrao;
  const n = Number(bruto);
  return Number.isFinite(n) ? n : padrao;
}

/** Modo mock: sem Gemini (VACINAI_MOCK=1 ou sem GEMINI_API_KEY). Busca local + resposta extrativa. */
export function modoMock(): boolean {
  return process.env.VACINAI_MOCK === "1" || !process.env.GEMINI_API_KEY;
}

/** Supabase disponível para leitura/escrita com a chave anon (nunca service_role aqui). */
export function supabaseConfigurado(): boolean {
  return Boolean(process.env.NEXT_PUBLIC_SUPABASE_URL && process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY);
}

/** Busca híbrida (pgvector + full-text) só quando há Gemini (embedding) e Supabase. */
export function buscaHibridaAtiva(): boolean {
  return !modoMock() && supabaseConfigurado();
}

export const config = {
  /** Trechos enviados ao modelo como CONTEXTO. */
  k: () => numeroEnv("VACINAI_K", 6),
  /** Candidatos pedidos ao banco antes da fusão com o boost por vacina. */
  candidatos: () => numeroEnv("VACINAI_CANDIDATOS", 20),
  /**
   * Limiar da busca local (BM25): fração da "massa" IDF da pergunta coberta pelo melhor trecho.
   * Abaixo disso, recusa sem chamar o modelo.
   */
  limiarCobertura: () => numeroEnv("VACINAI_LIMIAR_COBERTURA", 0.4),
  /** Limiar da busca híbrida: similaridade de cosseno máxima entre pergunta e trechos. */
  limiarSimilaridade: () => numeroEnv("VACINAI_LIMIAR_SIMILARIDADE", 0.5),
  modelo: () => process.env.GEMINI_MODEL || "gemini-2.5-flash",
  modeloEmbedding: () => process.env.GEMINI_EMBEDDING_MODEL || "gemini-embedding-001",
  dimensaoEmbedding: () => numeroEnv("EMBEDDING_DIM", 768),
  timeoutGeracaoMs: () => numeroEnv("VACINAI_TIMEOUT_GERACAO_MS", 15000),
  timeoutEmbeddingMs: () => numeroEnv("VACINAI_TIMEOUT_EMBEDDING_MS", 5000),
  timeoutBancoMs: () => numeroEnv("VACINAI_TIMEOUT_BANCO_MS", 5000),
};

/**
 * Etapa 5 da ingestão: gera embeddings dos chunks (data/chunks.json) com o
 * Gemini e faz upsert na tabela `chunks` do Supabase (pgvector).
 *
 * ATENÇÃO: este script usa SUPABASE_SERVICE_ROLE_KEY, que ignora RLS.
 * Ele roda SOMENTE na máquina de quem faz a ingestão. Nunca importe este
 * arquivo (nem a chave) em app/, components/ ou qualquer código do front.
 *
 * Uso:
 *   npx tsx --env-file=.env.local scripts/ingest/upload.ts [--substituir] [--lote=50]
 *
 *   --substituir  apaga antes as linhas do mesmo documento_id (útil quando
 *                 os ids de chunk mudarem entre versões do manual)
 *   --lote=N      chunks por chamada de embedding (padrão 50, máx. 100)
 *
 * Variáveis: GEMINI_API_KEY, GEMINI_EMBEDDING_MODEL (padrão gemini-embedding-001),
 * EMBEDDING_DIM (padrão 768), NEXT_PUBLIC_SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY.
 *
 * O texto embedado é "secao_titulo\ntexto" (task type RETRIEVAL_DOCUMENT).
 * As consultas devem usar o mesmo modelo/dimensão com task type RETRIEVAL_QUERY.
 */
import { existsSync, readFileSync } from "node:fs";
import { resolve } from "node:path";
import { GoogleGenAI } from "@google/genai";
import { createClient } from "@supabase/supabase-js";
import { DOCUMENTO_MANUAL, type ChunkManual } from "../../lib/types";

const RAIZ = resolve(import.meta.dirname, "..", "..");

function carregarEnvLocal(): void {
  // Conveniência: se não veio --env-file, tenta .env.local (nunca versionado).
  for (const nome of [".env.local", ".env"]) {
    const caminho = resolve(RAIZ, nome);
    if (existsSync(caminho) && typeof process.loadEnvFile === "function") {
      process.loadEnvFile(caminho);
    }
  }
}

function exigir(nome: string): string {
  const valor = process.env[nome]?.trim();
  if (!valor) {
    console.error(
      `Variável ${nome} ausente. Defina em .env.local (veja .env.example) e rode:\n` +
        "  npx tsx --env-file=.env.local scripts/ingest/upload.ts",
    );
    process.exit(1);
  }
  return valor;
}

function argumento(nome: string): string | undefined {
  const a = process.argv.find((x) => x === `--${nome}` || x.startsWith(`--${nome}=`));
  if (!a) return undefined;
  return a.includes("=") ? a.split("=", 2)[1] : "true";
}

function normalizarL2(v: number[]): number[] {
  // Com outputDimensionality < 3072 o gemini-embedding-001 não devolve vetor unitário.
  const norma = Math.sqrt(v.reduce((s, x) => s + x * x, 0)) || 1;
  return v.map((x) => x / norma);
}

const esperar = (ms: number) => new Promise((r) => setTimeout(r, ms));

async function comRetentativa<T>(fn: () => Promise<T>, rotulo: string): Promise<T> {
  let atraso = 2000;
  for (let tentativa = 1; ; tentativa++) {
    try {
      return await fn();
    } catch (e) {
      if (tentativa >= 6) throw e;
      const msg = e instanceof Error ? e.message : String(e);
      console.warn(`  ${rotulo}: falhou (${msg.slice(0, 120)}); nova tentativa em ${atraso / 1000}s`);
      await esperar(atraso);
      atraso = Math.min(atraso * 2, 60000);
    }
  }
}

async function main(): Promise<void> {
  carregarEnvLocal();
  const apiKey = exigir("GEMINI_API_KEY");
  const supabaseUrl = exigir("NEXT_PUBLIC_SUPABASE_URL");
  const serviceRole = exigir("SUPABASE_SERVICE_ROLE_KEY");
  const modelo = process.env.GEMINI_EMBEDDING_MODEL?.trim() || "gemini-embedding-001";
  const dim = Number(process.env.EMBEDDING_DIM || 768);
  if (dim !== 768) {
    console.error(`EMBEDDING_DIM=${dim}, mas a coluna chunks.embedding é vector(768).`);
    process.exit(1);
  }
  const lote = Math.min(100, Math.max(1, Number(argumento("lote") ?? 50)));

  const chunks = JSON.parse(readFileSync(resolve(RAIZ, "data", "chunks.json"), "utf-8")) as ChunkManual[];
  if (chunks.length === 0) {
    console.error("data/chunks.json está vazio. Rode antes: python3 scripts/ingest/chunks.py");
    process.exit(1);
  }

  const ai = new GoogleGenAI({ apiKey });
  const supabase = createClient(supabaseUrl, serviceRole, { auth: { persistSession: false } });

  if (argumento("substituir")) {
    const { error } = await supabase.from("chunks").delete().eq("documento_id", DOCUMENTO_MANUAL.id);
    if (error) throw new Error(`Falha ao apagar chunks antigos: ${error.message}`);
    console.log(`Linhas antigas de ${DOCUMENTO_MANUAL.id} apagadas.`);
  }

  console.log(`${chunks.length} chunks · modelo ${modelo} · dim ${dim} · lotes de ${lote}`);
  for (let i = 0; i < chunks.length; i += lote) {
    const grupo = chunks.slice(i, i + lote);
    const resposta = await comRetentativa(
      () =>
        ai.models.embedContent({
          model: modelo,
          contents: grupo.map((c) => `${c.secao_titulo}\n${c.texto}`),
          config: { taskType: "RETRIEVAL_DOCUMENT", outputDimensionality: dim },
        }),
      `embedding ${i}-${i + grupo.length}`,
    );
    const vetores = resposta.embeddings?.map((e) => e.values ?? []) ?? [];
    if (vetores.length !== grupo.length || vetores.some((v) => v.length !== dim)) {
      throw new Error(`Resposta de embedding inesperada no lote ${i} (${vetores.length} vetores).`);
    }
    const linhas = grupo.map((c, k) => ({ ...c, embedding: normalizarL2(vetores[k] ?? []) }));
    await comRetentativa(async () => {
      const { error } = await supabase.from("chunks").upsert(linhas, { onConflict: "id" });
      if (error) throw new Error(error.message);
    }, `upsert ${i}-${i + grupo.length}`);
    console.log(`  ${Math.min(i + lote, chunks.length)}/${chunks.length}`);
  }
  console.log("Upload concluído.");
}

main().catch((e: unknown) => {
  console.error(e instanceof Error ? e.message : e);
  process.exit(1);
});

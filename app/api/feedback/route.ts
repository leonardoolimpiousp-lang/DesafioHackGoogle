/**
 * POST /api/feedback — "Útil" / "Não útil, motivo" (P1-2). Sem dados pessoais: só hash da pergunta.
 * Grava em `feedback` com a chave anon (RLS permite só insert). Sem Supabase configurado: 204 e não grava.
 */
import { FeedbackRequestSchema } from "@/lib/rag/esquemas";
import { obterSupabaseAnon } from "@/lib/rag/supabase";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function POST(req: Request): Promise<Response> {
  let corpo: unknown;
  try {
    corpo = await req.json();
  } catch {
    corpo = null;
  }
  const entrada = FeedbackRequestSchema.safeParse(corpo);
  if (!entrada.success) {
    return Response.json({ mensagem: "Feedback inválido." }, { status: 400 });
  }

  const supabase = obterSupabaseAnon();
  if (supabase) {
    const { util, motivo, perguntaHash } = entrada.data;
    const { error } = await supabase.from("feedback").insert({
      util,
      motivo: motivo || null,
      pergunta_hash: perguntaHash ?? null,
    });
    // Feedback não é crítico: falha vai para o log e a UI segue normalmente.
    if (error) console.warn(JSON.stringify({ rota: "feedback", ok: false, codigo: error.code }));
  }
  return new Response(null, { status: 204 });
}

/**
 * POST /api/paciente — reescreve ficha ou resposta validada para a tela do paciente (P0-4).
 * Regras em lib/rag/paciente.ts (lista fechada de pictogramas, guarda anti-acréscimo, fallback determinístico).
 */
import type { PacienteResponse } from "@/lib/contracts";
import { PacienteRequestSchema } from "@/lib/rag/esquemas";
import { gerarTelaPaciente } from "@/lib/rag/paciente";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

function json(corpo: PacienteResponse, status: number): Response {
  return Response.json(corpo, { status, headers: { "Cache-Control": "no-store" } });
}

export async function POST(req: Request): Promise<Response> {
  let corpo: unknown;
  try {
    corpo = await req.json();
  } catch {
    corpo = null;
  }
  const entrada = PacienteRequestSchema.safeParse(corpo);
  if (!entrada.success) {
    return json({ ok: false, mensagem: "Pedido inválido para a tela do paciente." }, 400);
  }

  const inicio = performance.now();
  try {
    const r = await gerarTelaPaciente(entrada.data.fonte, entrada.data.nivel);
    if (!r) return json({ ok: false, mensagem: "Vacina não encontrada." }, 404);
    console.info(
      JSON.stringify({
        rota: "paciente",
        ok: true,
        latencia_ms: Math.round(performance.now() - inicio),
        fonte: entrada.data.fonte.tipo,
        nivel: entrada.data.nivel,
        origem: r.origem,
        motivo: r.motivo ?? null,
        blocos: r.tela.blocos.length,
      }),
    );
    return json({ ok: true, tela: r.tela }, 200);
  } catch (e) {
    console.error(
      JSON.stringify({ rota: "paciente", ok: false, detalhe: e instanceof Error ? e.message : String(e) }),
    );
    return json({ ok: false, mensagem: "Não foi possível montar a tela agora." }, 500);
  }
}

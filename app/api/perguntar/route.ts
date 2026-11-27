/**
 * POST /api/perguntar — pergunta livre com citação (P0-2/P0-3).
 * Resposta em NDJSON (lib/contracts.ts → PerguntarEvento): "status" imediato, depois "final" já validado,
 * ou "erro" com código. Não emitimos "delta": o "final" é a única verdade exibida.
 * Log: latência e metadados, nunca o texto da pergunta.
 */
import type { PerguntarEvento } from "@/lib/contracts";
import { PerguntarRequestSchema } from "@/lib/rag/esquemas";
import { MENSAGEM_ERRO, classificarErro } from "@/lib/rag/erros";
import { responderPergunta } from "@/lib/rag/pipeline";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

const CABECALHOS = {
  "Content-Type": "application/x-ndjson; charset=utf-8",
  "Cache-Control": "no-store",
  "X-Content-Type-Options": "nosniff",
};

function linha(evento: PerguntarEvento): string {
  return `${JSON.stringify(evento)}\n`;
}

export async function POST(req: Request): Promise<Response> {
  let corpo: unknown;
  try {
    corpo = await req.json();
  } catch {
    corpo = null;
  }
  const entrada = PerguntarRequestSchema.safeParse(corpo);
  if (!entrada.success) {
    return new Response(
      linha({ type: "erro", mensagem: MENSAGEM_ERRO.entrada_invalida, codigo: "entrada_invalida" }),
      { status: 400, headers: CABECALHOS },
    );
  }
  const pergunta = entrada.data.pergunta;
  const inicio = performance.now();
  const encoder = new TextEncoder();

  const stream = new ReadableStream<Uint8Array>({
    async start(controller) {
      const enviar = (e: PerguntarEvento) => controller.enqueue(encoder.encode(linha(e)));
      enviar({ type: "status", mensagem: "Consultando o manual…" });
      try {
        const r = await responderPergunta(pergunta);
        enviar({ type: "final", resposta: r.resposta, trechos: r.trechos });
        console.info(
          JSON.stringify({
            rota: "perguntar",
            ok: true,
            latencia_ms: Math.round(performance.now() - inicio),
            busca: r.meta.busca,
            geracao: r.meta.geracao,
            relevante: r.meta.relevante,
            evidencia: r.meta.melhorEvidencia,
            recuperados: r.meta.recuperados,
            consta: r.resposta.consta_no_manual,
            citacoes: r.resposta.citacoes.length,
            descartadas: r.meta.descartadas,
          }),
        );
      } catch (e) {
        const erro = classificarErro(e);
        enviar({ type: "erro", mensagem: MENSAGEM_ERRO[erro.codigo], codigo: erro.codigo });
        console.error(
          JSON.stringify({
            rota: "perguntar",
            ok: false,
            latencia_ms: Math.round(performance.now() - inicio),
            codigo: erro.codigo,
            detalhe: erro.message,
          }),
        );
      } finally {
        controller.close();
      }
    },
  });

  return new Response(stream, { status: 200, headers: CABECALHOS });
}

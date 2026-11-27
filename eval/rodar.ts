/**
 * Avaliação do pipeline RAG (sem HTTP). Uso:
 *   VACINAI_MOCK=1 npx tsx eval/rodar.ts      # busca local + resposta extrativa
 *   npx tsx eval/rodar.ts                      # com GEMINI_API_KEY (e Supabase, se houver) em .env.local
 * Mede: recusa correta (fora do manual), falsa recusa, presença de citação, citação esperada (quando o PRD dá),
 * latência p50/p95 e, no nível "bem-simples", palavras por frase. Grava eval/resultado.json.
 * A conferência de conteúdo correto continua manual (PRD, "Métricas").
 */
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const raiz = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const envLocal = path.join(raiz, ".env.local");
if (existsSync(envLocal)) process.loadEnvFile(envLocal);

interface Esperado {
  consta_no_manual: boolean;
  secao?: string;
  pagina?: number;
  paginaFim?: number;
}
interface PerguntaEval {
  id: string;
  grupo: "profissional" | "cidadao" | "fora";
  pergunta: string;
  esperado: Esperado;
}

function percentil(valores: number[], p: number): number {
  if (valores.length === 0) return 0;
  const ord = [...valores].sort((a, b) => a - b);
  const idx = Math.min(ord.length - 1, Math.max(0, Math.ceil((p / 100) * ord.length) - 1));
  return ord[idx]!;
}

const pct = (n: number, d: number) => (d === 0 ? "n/a" : `${((100 * n) / d).toFixed(0)}% (${n}/${d})`);

async function main() {
  // Import dinâmico: o ambiente (.env.local) precisa estar carregado antes dos módulos lerem a config.
  const { responderPergunta } = await import("@/lib/rag/pipeline");
  const { gerarTelaPaciente } = await import("@/lib/rag/paciente");
  const { secaoCasa } = await import("@/lib/rag/validador");
  const { contarPalavras, dividirFrases } = await import("@/lib/rag/normalizar");
  const { modoMock, buscaHibridaAtiva } = await import("@/lib/rag/config");

  const perguntas = JSON.parse(readFileSync(path.join(raiz, "eval/perguntas.json"), "utf8")) as PerguntaEval[];
  const linhas: Record<string, unknown>[] = [];
  const latencias: number[] = [];
  const palavrasPorFrase: number[] = [];
  let erros = 0;

  for (const q of perguntas) {
    try {
      const r = await responderPergunta(q.pergunta);
      latencias.push(r.meta.latenciaMs);
      const consta = r.resposta.consta_no_manual;
      const temCitacao = r.resposta.citacoes.length > 0;
      let citacaoEsperada: boolean | null = null;
      if (q.esperado.consta_no_manual && (q.esperado.secao || q.esperado.pagina)) {
        const ini = q.esperado.pagina;
        const fim = q.esperado.paginaFim ?? q.esperado.pagina;
        citacaoEsperada = r.resposta.citacoes.some(
          (c) =>
            (!q.esperado.secao || secaoCasa(c.secao, q.esperado.secao)) &&
            (ini === undefined || (c.pagina >= ini && c.pagina <= fim!)),
        );
      }

      let maxPalavras: number | null = null;
      if (consta) {
        const tela = await gerarTelaPaciente(
          { tipo: "resposta", pergunta: q.pergunta, resposta: r.resposta },
          "bem-simples",
        );
        const contagens = (tela?.tela.blocos ?? []).flatMap((b) => dividirFrases(b.texto).map(contarPalavras));
        palavrasPorFrase.push(...contagens);
        maxPalavras = contagens.length ? Math.max(...contagens) : 0;
      }

      linhas.push({
        id: q.id,
        grupo: q.grupo,
        esperado: q.esperado.consta_no_manual ? "consta" : "recusa",
        obtido: consta ? "consta" : "recusa",
        acerto_consta: consta === q.esperado.consta_no_manual,
        citacao: temCitacao,
        citacao_esperada: citacaoEsperada,
        evidencia: r.meta.melhorEvidencia,
        geracao: r.meta.geracao,
        latencia_ms: Math.round(r.meta.latenciaMs),
        bem_simples_max_palavras: maxPalavras,
      });
    } catch (e) {
      erros++;
      linhas.push({ id: q.id, grupo: q.grupo, erro: e instanceof Error ? e.message : String(e) });
    }
  }

  const ok = linhas.filter((l) => !("erro" in l));
  const fora = ok.filter((l) => l.grupo === "fora");
  const dentro = ok.filter((l) => l.grupo !== "fora");
  const respondidas = ok.filter((l) => l.obtido === "consta");
  const comEsperado = ok.filter((l) => l.citacao_esperada !== null && l.citacao_esperada !== undefined);

  const resumo = {
    data: new Date().toISOString(),
    modo: { mock: modoMock(), busca: buscaHibridaAtiva() ? "hibrida" : "local" },
    total: perguntas.length,
    erros,
    recusa_correta_fora: pct(fora.filter((l) => l.obtido === "recusa").length, fora.length),
    falsa_recusa_dentro: pct(dentro.filter((l) => l.obtido === "recusa").length, dentro.length),
    respondidas_com_citacao: pct(respondidas.filter((l) => l.citacao).length, respondidas.length),
    citacao_esperada_PRD: pct(comEsperado.filter((l) => l.citacao_esperada).length, comEsperado.length),
    latencia_p50_ms: Math.round(percentil(latencias, 50)),
    latencia_p95_ms: Math.round(percentil(latencias, 95)),
    bem_simples: {
      frases: palavrasPorFrase.length,
      max_palavras: palavrasPorFrase.length ? Math.max(...palavrasPorFrase) : 0,
      media_palavras: palavrasPorFrase.length
        ? Number((palavrasPorFrase.reduce((a, b) => a + b, 0) / palavrasPorFrase.length).toFixed(1))
        : 0,
      frases_ate_15: pct(palavrasPorFrase.filter((n) => n <= 15).length, palavrasPorFrase.length),
    },
  };

  writeFileSync(path.join(raiz, "eval/resultado.json"), `${JSON.stringify({ resumo, linhas }, null, 2)}\n`);
  console.table(linhas);
  console.table(Object.entries(resumo).map(([metrica, valor]) => ({ metrica, valor: typeof valor === "object" ? JSON.stringify(valor) : valor })));
  console.log("Resultado gravado em eval/resultado.json");
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});

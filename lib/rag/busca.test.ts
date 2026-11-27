import { beforeAll, describe, expect, it } from "vitest";
import type { ChunkManual } from "@/lib/types";
import { buscar, detectarVacinas } from "./busca";
import { respostaExtrativa } from "./mock";
import { validarResposta } from "./validador";

beforeAll(() => {
  process.env.VACINAI_MOCK = "1";
});

const base = { documento_id: "manual-normas-vacinacao", versao: "2024-2ed-rev", campo: null };
const FIXTURE: ChunkManual[] = [
  {
    ...base,
    id: "scr-simult",
    secao_id: "12.2.12",
    secao_titulo: "Vacina sarampo, caxumba e rubéola",
    pagina_ini: 205,
    pagina_fim: 206,
    vacina_slug: "triplice-viral",
    texto:
      "Em crianças menores de 2 anos, não administrar a vacina tríplice viral simultaneamente com a vacina febre amarela. " +
      "Respeitar o intervalo entre as duas vacinas.",
  },
  {
    ...base,
    id: "conservacao",
    secao_id: "9.4.3",
    secao_titulo: "Conservação dos imunobiológicos",
    pagina_ini: 119,
    pagina_fim: 119,
    vacina_slug: null,
    texto: "Os imunobiológicos devem ser conservados em temperatura positiva na câmara refrigerada.",
  },
  {
    ...base,
    id: "bcg-lesao",
    secao_id: "12.2.1",
    secao_titulo: "Vacina BCG",
    pagina_ini: 177,
    pagina_fim: 181,
    vacina_slug: "bcg",
    texto: "A lesão vacinal da BCG evolui com mácula, pústula, crosta e cicatriz. Não cobrir a lesão.",
  },
];

describe("busca local (mock)", () => {
  it("acha o trecho de simultaneidade SCR + febre amarela", async () => {
    const r = await buscar("Posso aplicar tríplice viral e febre amarela juntas num bebê?", { chunks: FIXTURE });
    expect(r.modo).toBe("local");
    expect(r.trechos[0]?.chunk.id).toBe("scr-simult");
    expect(r.relevante).toBe(true);
  });

  it("acha pela sigla e sem acento", async () => {
    const r = await buscar("conservacao dos imunobiologicos", { chunks: FIXTURE });
    expect(r.trechos[0]?.chunk.id).toBe("conservacao");
    const r2 = await buscar("cuidados com a lesão da BCG", { chunks: FIXTURE });
    expect(r2.trechos[0]?.chunk.id).toBe("bcg-lesao");
  });

  it("pergunta fora do manual fica abaixo do limiar", async () => {
    const r = await buscar("Qual o esquema da vacina da dengue?", { chunks: FIXTURE });
    expect(r.relevante).toBe(false);
  });

  it("usa o fixture data/chunks.json por padrão e o boost por apelido da ficha", async () => {
    expect(detectarVacinas("vacina contra sarampo").slugs).toContain("triplice-viral");
    expect(detectarVacinas("SCR").slugs).toContain("triplice-viral");
    const r = await buscar("simultaneidade da vacina contra sarampo");
    expect(r.trechos[0]?.chunk.vacina_slug).toBe("triplice-viral");
  });

  it("resposta extrativa cita o melhor trecho e passa no validador", async () => {
    const r = await buscar("tríplice viral e febre amarela em menores de 2 anos", { chunks: FIXTURE });
    const bruta = respostaExtrativa("tríplice viral e febre amarela em menores de 2 anos", r.trechos);
    const v = validarResposta(bruta, r.trechos.map((t) => t.chunk));
    expect(v.resposta.consta_no_manual).toBe(true);
    expect(v.resposta.citacoes[0]).toMatchObject({ secao: "12.2.12", pagina: 205, paginaFim: 206, chunkId: "scr-simult" });
    expect(v.resposta.resposta).toMatch(/febre amarela/);
  });
});

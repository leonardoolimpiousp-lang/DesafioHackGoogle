import { describe, expect, it } from "vitest";
import type { ChunkManual, RespostaRAG } from "@/lib/types";
import { MENSAGEM_RECUSA } from "./recusa";
import { secaoCasa, validarResposta } from "./validador";

const chunk = (over: Partial<ChunkManual>): ChunkManual => ({
  id: "c1",
  documento_id: "manual-normas-vacinacao",
  versao: "2024-2ed-rev",
  secao_id: "12.2.12",
  secao_titulo: "Vacina sarampo, caxumba e rubéola",
  pagina_ini: 205,
  pagina_fim: 206,
  vacina_slug: "triplice-viral",
  campo: "simultaneidade",
  texto: "Texto original do manual sobre simultaneidade.",
  ...over,
});

const recuperados = [chunk({}), chunk({ id: "c2", secao_id: "Quadro 12", pagina_ini: 98, pagina_fim: 98, texto: "Quadro." })];

const resposta = (citacoes: RespostaRAG["citacoes"], consta = true): RespostaRAG => ({
  resposta: "Em menores de 2 anos, não aplicar simultaneamente.",
  citacoes,
  consta_no_manual: consta,
  confianca: "alta",
});

describe("validador de citações", () => {
  it("mantém citação que casa seção e página e anexa trecho e chunkId", () => {
    const v = validarResposta(resposta([{ secao: "12.2.12", pagina: 205, paginaFim: 206 }]), recuperados);
    expect(v.resposta.consta_no_manual).toBe(true);
    expect(v.resposta.citacoes).toEqual([
      { secao: "12.2.12", pagina: 205, paginaFim: 206, trecho: "Texto original do manual sobre simultaneidade.", chunkId: "c1" },
    ]);
    expect(v.trechos).toEqual(v.resposta.citacoes);
  });

  it("descarta citação de seção que não foi recuperada", () => {
    const v = validarResposta(
      resposta([
        { secao: "12.2.12", pagina: 205 },
        { secao: "12.2.7", pagina: 205 },
      ]),
      recuperados,
    );
    expect(v.resposta.citacoes).toHaveLength(1);
    expect(v.descartadas).toBe(1);
  });

  it("descarta citação com página fora do intervalo do trecho", () => {
    const v = validarResposta(resposta([{ secao: "12.2.12", pagina: 210 }]), recuperados);
    expect(v.resposta.consta_no_manual).toBe(false);
    expect(v.resposta.resposta).toBe(MENSAGEM_RECUSA);
  });

  it("sem citação vira recusa", () => {
    const v = validarResposta(resposta([]), recuperados);
    expect(v.resposta.consta_no_manual).toBe(false);
    expect(v.resposta.citacoes).toEqual([]);
    expect(v.trechos).toEqual([]);
  });

  it("consta_no_manual=false vira recusa mesmo com citação válida", () => {
    const v = validarResposta(resposta([{ secao: "12.2.12", pagina: 205 }], false), recuperados);
    expect(v.resposta.resposta).toBe(MENSAGEM_RECUSA);
  });

  it("aceita subseção e seção-mãe, e quadros pelo nome", () => {
    expect(secaoCasa("12.2.12.1", "12.2.12")).toBe(true);
    expect(secaoCasa("§ 12.2.12", "12.2.12")).toBe(true);
    expect(secaoCasa("12.2.1", "12.2.12")).toBe(false);
    expect(secaoCasa("quadro 12", "Quadro 12")).toBe(true);
    expect(secaoCasa("Quadro 1", "Quadro 12")).toBe(false);

    const v = validarResposta(resposta([{ secao: "12.2", pagina: 206 }]), recuperados);
    expect(v.resposta.citacoes[0]?.secao).toBe("12.2.12");
  });

  it("remove paginaFim fora do trecho e deduplica", () => {
    const v = validarResposta(
      resposta([
        { secao: "12.2.12", pagina: 205, paginaFim: 230 },
        { secao: "12.2.12", pagina: 205 },
      ]),
      recuperados,
    );
    expect(v.resposta.citacoes).toHaveLength(1);
    expect(v.resposta.citacoes[0]?.paginaFim).toBeUndefined();
  });
});

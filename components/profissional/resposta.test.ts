import { describe, expect, it } from "vitest";
import {
  anexarTrechos,
  citacoesUnicas,
  hashPergunta,
  nomeAcessivelCitacao,
  rotuloCitacao,
  separarPrimeiraFrase,
} from "./resposta";

describe("rotuloCitacao", () => {
  it("mostra página única ou intervalo", () => {
    expect(rotuloCitacao({ secao: "12.2.12", pagina: 204 })).toBe("§ 12.2.12 · p. 204");
    expect(rotuloCitacao({ secao: "12.2.12", pagina: 203, paginaFim: 206 })).toBe("§ 12.2.12 · p. 203–206");
  });

  it("gera o nome acessível do design system", () => {
    expect(nomeAcessivelCitacao({ secao: "12.2.12", pagina: 204 })).toBe(
      "Fonte: seção 12.2.12, página 204 do manual. Abrir trecho",
    );
  });
});

describe("separarPrimeiraFrase", () => {
  it("separa na primeira frase", () => {
    expect(separarPrimeiraFrase("Frase um. Frase dois. Três.")).toEqual({
      primeira: "Frase um.",
      resto: "Frase dois. Três.",
    });
  });

  it("não corta em abreviação de página nem em número de seção", () => {
    expect(separarPrimeiraFrase("Veja a p. 204 e o § 12.2.12 do manual. Depois confira.")).toEqual({
      primeira: "Veja a p. 204 e o § 12.2.12 do manual.",
      resto: "Depois confira.",
    });
  });

  it("devolve tudo como primeira frase quando há uma só", () => {
    expect(separarPrimeiraFrase("  Uma frase só  ")).toEqual({ primeira: "Uma frase só", resto: "" });
  });
});

describe("anexarTrechos", () => {
  it("liga citação ao trecho por chunkId ou por seção e página", () => {
    const r = anexarTrechos(
      [
        { secao: "1", pagina: 2, chunkId: "c1" },
        { secao: "3", pagina: 4 },
        { secao: "9", pagina: 9 },
      ],
      [
        { secao: "x", pagina: 0, chunkId: "c1", trecho: "A" },
        { secao: "3", pagina: 4, trecho: "B" },
      ],
    );
    expect(r.map((c) => c.trecho)).toEqual(["A", "B", undefined]);
  });

  it("remove citações repetidas", () => {
    expect(
      citacoesUnicas([
        { secao: "1", pagina: 2 },
        { secao: "1", pagina: 2 },
        { secao: "1", pagina: 3 },
      ]),
    ).toHaveLength(2);
  });
});

describe("hashPergunta", () => {
  it("gera SHA-256 hex estável, ignorando caixa e espaços nas pontas", async () => {
    const a = await hashPergunta("  Pergunta de Teste ");
    const b = await hashPergunta("pergunta de teste");
    expect(a).toBe(b);
    expect(a).toMatch(/^[0-9a-f]{64}$/);
  });
});

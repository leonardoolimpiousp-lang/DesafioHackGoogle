import { describe, expect, it } from "vitest";
import { contarPalavras, dividirFrases, normalizar, tokenizar } from "./normalizar";

describe("normalizar", () => {
  it("remove acentos e baixa a caixa", () => {
    expect(normalizar("Rubéola, VACINAÇÃO e Contraindicações")).toBe("rubeola, vacinacao e contraindicacoes");
  });

  it("casa termos com e sem acento", () => {
    expect(tokenizar("tríplice")).toEqual(tokenizar("triplice"));
    expect(tokenizar("contraindicações")).toEqual(tokenizar("contraindicacao"));
  });

  it("remove stopwords e aplica radical leve", () => {
    const t = tokenizar("Qual o esquema das vacinas para a criança?");
    expect(t).not.toContain("qual");
    expect(t).not.toContain("o");
    expect(t).not.toContain("para");
    expect(t).toEqual(tokenizar("esquema vacina criancas"));
  });

  it("preserva siglas (sem radical, sem virar stopword) e casa maiúscula/minúscula", () => {
    const t = tokenizar("Aplicar SCR, VFA e BCG; reforço com dTpa e HPV4");
    expect(t).toEqual(expect.arrayContaining(["scr", "vfa", "bcg", "dtpa", "hpv4"]));
    expect(tokenizar("scr")).toEqual(["scr"]);
    // "dt" teria só 2 letras, mas é sigla
    expect(tokenizar("vacina dT")).toContain("dt");
  });

  it("mantém números", () => {
    expect(tokenizar("intervalo de 30 dias")).toContain("30");
  });

  it("divide frases e conta palavras", () => {
    expect(dividirFrases("Primeira frase. Segunda frase? Terceira")).toHaveLength(3);
    expect(contarPalavras("Volte à UBS em 30 dias.")).toBe(6);
  });
});

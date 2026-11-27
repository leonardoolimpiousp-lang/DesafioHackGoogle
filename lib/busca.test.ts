import { describe, expect, it } from "vitest";
import { buscarVacinas, distancia, normalizar, type ItemBusca } from "./busca";

// Fichas de teste (só os campos da busca). Não são conteúdo clínico.
const ITENS: ItemBusca[] = [
  {
    slug: "triplice-viral",
    nome: "Vacina sarampo, caxumba e rubéola (tríplice viral)",
    sigla: "SCR",
    apelidos: ["tríplice viral", "SCR", "sarampo", "caxumba", "rubéola"],
    publicos: ["crianca", "adolescente", "adulto"],
  },
  {
    slug: "febre-amarela",
    nome: "Vacina febre amarela (atenuada)",
    sigla: "VFA",
    apelidos: ["febre amarela", "VFA", "FA"],
    publicos: ["crianca", "adulto"],
  },
  {
    slug: "tetraviral",
    nome: "Vacina sarampo, caxumba, rubéola e varicela (tetraviral)",
    sigla: "SCRV",
    apelidos: ["tetraviral", "SCRV", "varicela", "catapora", "sarampo"],
    publicos: ["crianca"],
  },
  {
    slug: "influenza",
    nome: "Vacina influenza trivalente",
    apelidos: ["gripe", "influenza"],
    publicos: ["crianca", "gestante", "idoso"],
  },
];

const slugs = (termo: string) => buscarVacinas(ITENS, termo).map((r) => r.item.slug);

describe("normalizar", () => {
  it("remove acento, caixa e pontuação", () => {
    expect(normalizar("  Tríplice-VIRAL! ")).toBe("triplice viral");
  });
});

describe("distancia", () => {
  it("conta inserção, remoção, troca e transposição", () => {
    expect(distancia("trplice", "triplice")).toBe(1);
    expect(distancia("tirplice", "triplice")).toBe(1);
    expect(distancia("abc", "abc")).toBe(0);
  });
});

describe("buscarVacinas", () => {
  it("acha por nome sem acento", () => {
    expect(slugs("triplice")[0]).toBe("triplice-viral");
  });

  it("acha por sigla, em qualquer caixa", () => {
    expect(slugs("SCR")[0]).toBe("triplice-viral");
    expect(slugs("scr")[0]).toBe("triplice-viral");
  });

  it("acha por doença e devolve todas as vacinas que a cobrem", () => {
    const r = slugs("sarampo");
    expect(r).toContain("triplice-viral");
    expect(r).toContain("tetraviral");
    expect(r).not.toContain("febre-amarela");
  });

  it("acha por nome composto", () => {
    expect(slugs("febre amarela")[0]).toBe("febre-amarela");
  });

  it("acha VFA", () => {
    expect(slugs("VFA")).toEqual(["febre-amarela"]);
  });

  it("tolera erro de digitação", () => {
    expect(slugs("trplice")[0]).toBe("triplice-viral");
    expect(slugs("febre amarla")[0]).toBe("febre-amarela");
  });

  it("informa o termo que casou (ex.: gripe → influenza)", () => {
    const [primeiro] = buscarVacinas(ITENS, "gripe");
    expect(primeiro?.item.slug).toBe("influenza");
    expect(primeiro?.casouCom).toBe("gripe");
  });

  it("devolve vazio para termo inexistente ou vazio", () => {
    expect(slugs("dengue")).toEqual([]);
    expect(slugs("xyzw")).toEqual([]);
    expect(slugs("   ")).toEqual([]);
  });

  it("não aplica tolerância em siglas curtas", () => {
    expect(slugs("SCX")).toEqual([]);
  });

  it("ranqueia correspondência exata acima de prefixo", () => {
    const r = buscarVacinas(ITENS, "SCR");
    expect(r[0]?.item.slug).toBe("triplice-viral");
    expect(r[1]?.item.slug).toBe("tetraviral");
  });
});

import { describe, expect, it } from "vitest";
import { PICTOGRAMAS } from "../types";
import { lerProximaDose, montarCartao, NORMAL_POR_VACINA } from "./cartao";
import { ehDataIso, formatarDataBR, formatarPaginas } from "./formatar";
import { ORIENTACOES_ALARME, ORIENTACOES_ESPERA, ORIENTACOES_RETORNO } from "./orientacoes";
import { lerRespostaPaciente, validarTela } from "./tela";

const contarPalavras = (t: string) => t.trim().split(/\s+/).length;

describe("montarCartao", () => {
  it("BCG traz a evolução normal da lesão vacinal (p. 181)", () => {
    const c = montarCartao({ slug: "bcg" });
    expect(c.vacinaSlug).toBe("bcg");
    expect(c.normal).not.toBeNull();
    const textos = c.normal!.map((b) => b.texto).join(" ");
    expect(textos).toContain("3 a 4 semanas");
    expect(textos).toContain("4 e 5 semanas");
    expect(textos).toContain("6 e 12 semanas");
    expect(textos).toContain("água e sabão");
    expect(c.paginasFonte).toContain(181);
  });

  it("vacina sem evolução descrita no manual → normal null", () => {
    const c = montarCartao({ slug: "triplice-viral" });
    expect(c.normal).toBeNull();
    expect(c.paginasFonte).not.toContain(181);
  });

  it("slug desconhecido também → normal null (nunca inventa)", () => {
    expect(montarCartao({ slug: "dengue" }).normal).toBeNull();
  });

  it("alarme sempre traz as orientações gerais de anafilaxia e retorno", () => {
    const c = montarCartao({ slug: "triplice-viral" });
    expect(c.alarme.map((b) => b.pictograma)).toEqual(expect.arrayContaining(["falta-ar", "alergia", "retorno"]));
    expect(c.alarme).toHaveLength(ORIENTACOES_ALARME.length);
  });

  it("páginas da fonte: gerais (83, 84, 272, 287), ordenadas e sem repetição", () => {
    expect(montarCartao({ slug: "triplice-viral" }).paginasFonte).toEqual([83, 84, 272, 287]);
    expect(montarCartao({ slug: "bcg" }).paginasFonte).toEqual([83, 84, 181, 272, 287]);
  });

  it("próxima dose: null por padrão; repassada sem alteração quando informada", () => {
    expect(montarCartao({ slug: "bcg" }).proximaDose).toBeNull();
    const dose = { rotulo: "D2", data: "2027-03-15" };
    expect(montarCartao({ slug: "triplice-viral" }, dose).proximaDose).toEqual(dose);
  });

  it("é determinístico e não compartilha referência com as constantes", () => {
    const a = montarCartao({ slug: "bcg" });
    const b = montarCartao({ slug: "bcg" });
    expect(a).toEqual(b);
    a.alarme[0]!.texto = "alterado";
    expect(montarCartao({ slug: "bcg" }).alarme[0]!.texto).not.toBe("alterado");
  });

  it("não expõe metadados de fonte nos blocos da tela", () => {
    const c = montarCartao({ slug: "bcg" });
    for (const b of [...c.alarme, ...(c.normal ?? [])]) expect(Object.keys(b).sort()).toEqual(["pictograma", "texto"]);
  });
});

describe("textos fixos", () => {
  const todos = [
    ...ORIENTACOES_ESPERA,
    ...ORIENTACOES_ALARME,
    ...ORIENTACOES_RETORNO,
    ...Object.values(NORMAL_POR_VACINA).flat(),
  ];

  it("têm página impressa, seção e pictograma da biblioteca fechada", () => {
    for (const o of todos) {
      expect(o.pagina).toBeGreaterThan(0);
      expect(o.secao).not.toBe("");
      if (o.pictograma !== null) expect(PICTOGRAMAS).toContain(o.pictograma);
    }
  });

  it("frases de até 15 palavras (voz do paciente, design system §5)", () => {
    for (const o of todos) expect(contarPalavras(o.texto), o.texto).toBeLessThanOrEqual(15);
  });
});

describe("lerProximaDose", () => {
  it("rótulo vazio → sem próxima dose", () => {
    expect(lerProximaDose("", "2027-03-15")).toBeNull();
    expect(lerProximaDose("   ", "")).toBeNull();
  });
  it("rótulo sem data → só rótulo", () => {
    expect(lerProximaDose(" D2 ", "")).toEqual({ rotulo: "D2" });
  });
  it("rótulo e data válidos", () => {
    expect(lerProximaDose("Reforço", "2027-03-15")).toEqual({ rotulo: "Reforço", data: "2027-03-15" });
  });
  it("data inválida → erro, nunca corrige", () => {
    expect(() => lerProximaDose("D2", "2027-02-30")).toThrow();
    expect(() => lerProximaDose("D2", "15/03/2027")).toThrow();
  });
});

describe("formatar", () => {
  it("datas", () => {
    expect(ehDataIso("2028-02-29")).toBe(true);
    expect(ehDataIso("2027-02-29")).toBe(false);
    expect(formatarDataBR("2026-02-12")).toBe("12/02/2026");
    expect(() => formatarDataBR("ontem")).toThrow();
  });
  it("páginas", () => {
    expect(formatarPaginas([])).toBe("");
    expect(formatarPaginas([204])).toBe("204");
    expect(formatarPaginas([287, 83, 84, 84])).toBe("83, 84 e 287");
  });
});

describe("validarTela", () => {
  const base = { nivel: "simples", titulo: "Por que esta vacina", blocos: [{ pictograma: "febre", texto: "Pode dar febre." }], paginasFonte: [204] };

  it("aceita tela válida", () => {
    expect(validarTela(base)).toEqual(base);
  });
  it("pictograma fora da biblioteca vira null; bloco vazio é descartado", () => {
    const t = validarTela({ ...base, blocos: [{ pictograma: "foguete", texto: "Texto." }, { pictograma: null, texto: "  " }] });
    expect(t?.blocos).toEqual([{ pictograma: null, texto: "Texto." }]);
  });
  it("recusa nível inválido ou sem blocos", () => {
    expect(validarTela({ ...base, nivel: "medio" })).toBeNull();
    expect(validarTela({ ...base, blocos: [] })).toBeNull();
  });
  it("lerRespostaPaciente: erro do servidor e corpo malformado", () => {
    expect(lerRespostaPaciente({ ok: false, mensagem: "Ficha não encontrada." })).toEqual({ erro: "Ficha não encontrada." });
    expect(lerRespostaPaciente({ ok: true })).toEqual({ erro: "A explicação chegou incompleta." });
    expect(lerRespostaPaciente({ ok: true, tela: base })).toEqual({ tela: base });
  });
});

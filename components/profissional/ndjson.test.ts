import { describe, expect, it } from "vitest";
import type { PerguntarEvento } from "@/lib/contracts";
import { criarLeitorLinhas, interpretarLinha, lerEventos } from "./ndjson";

function streamDe(pedacos: Uint8Array[]): ReadableStream<Uint8Array> {
  return new ReadableStream({
    start(c) {
      for (const p of pedacos) c.enqueue(p);
      c.close();
    },
  });
}

async function coletar(pedacos: Uint8Array[]): Promise<PerguntarEvento[]> {
  const eventos: PerguntarEvento[] = [];
  for await (const ev of lerEventos(streamDe(pedacos))) eventos.push(ev);
  return eventos;
}

const enc = new TextEncoder();

const FINAL = {
  type: "final",
  resposta: {
    resposta: "Texto de teste.",
    citacoes: [{ secao: "1.1", pagina: 10 }],
    consta_no_manual: true,
    confianca: "alta",
  },
  trechos: [{ secao: "1.1", pagina: 10, trecho: "Trecho de teste." }],
};

describe("criarLeitorLinhas", () => {
  it("junta linhas partidas entre pedaços", () => {
    const l = criarLeitorLinhas();
    expect(l.empurrar('{"a":')).toEqual([]);
    expect(l.empurrar('1}\n{"b"')).toEqual(['{"a":1}']);
    expect(l.empurrar(":2}\r\n\n")).toEqual(['{"b":2}']);
    expect(l.finalizar()).toEqual([]);
  });

  it("devolve a última linha sem \\n no fim do stream", () => {
    const l = criarLeitorLinhas();
    expect(l.empurrar('{"a":1}')).toEqual([]);
    expect(l.finalizar()).toEqual(['{"a":1}']);
  });
});

describe("interpretarLinha", () => {
  it("ignora JSON inválido e eventos desconhecidos", () => {
    expect(interpretarLinha("{quebrado")).toBeNull();
    expect(interpretarLinha('{"type":"outro"}')).toBeNull();
    expect(interpretarLinha('{"type":"delta"}')).toBeNull();
    expect(interpretarLinha("[1,2]")).toBeNull();
  });

  it("rejeita final sem os campos obrigatórios", () => {
    expect(interpretarLinha('{"type":"final","resposta":{"resposta":"x"}}')).toBeNull();
  });

  it("normaliza código de erro desconhecido para interno", () => {
    expect(interpretarLinha('{"type":"erro","codigo":"xpto","mensagem":"falhou"}')).toEqual({
      type: "erro",
      codigo: "interno",
      mensagem: "falhou",
    });
  });
});

describe("lerEventos", () => {
  it("lê a sequência status → delta → final em pedaços arbitrários", async () => {
    const texto =
      [
        JSON.stringify({ type: "status", mensagem: "Consultando o manual…" }),
        JSON.stringify({ type: "delta", texto: "Texto " }),
        JSON.stringify(FINAL),
      ].join("\n") + "\n";
    const bytes = enc.encode(texto);
    // corta a cada 7 bytes: parte linhas e o caractere "…" (3 bytes em UTF-8)
    const pedacos: Uint8Array[] = [];
    for (let i = 0; i < bytes.length; i += 7) pedacos.push(bytes.slice(i, i + 7));

    const eventos = await coletar(pedacos);
    expect(eventos.map((e) => e.type)).toEqual(["status", "delta", "final"]);
    expect(eventos[0]).toEqual({ type: "status", mensagem: "Consultando o manual…" });
    expect(eventos[2]).toEqual(FINAL);
  });

  it("não perde acento cortado entre dois pedaços", async () => {
    const bytes = enc.encode(JSON.stringify({ type: "delta", texto: "vacinação" }));
    const meio = bytes.indexOf(0xc3) + 1; // entre os 2 bytes do "ç"
    const eventos = await coletar([bytes.slice(0, meio), bytes.slice(meio)]);
    expect(eventos).toEqual([{ type: "delta", texto: "vacinação" }]);
  });

  it("pula linhas inválidas e continua", async () => {
    const eventos = await coletar([
      enc.encode('lixo\n{"type":"delta","texto":"a"}\n\n{"type":"erro","codigo":"limite","mensagem":"m"}'),
    ]);
    expect(eventos).toEqual([
      { type: "delta", texto: "a" },
      { type: "erro", codigo: "limite", mensagem: "m" },
    ]);
  });
});

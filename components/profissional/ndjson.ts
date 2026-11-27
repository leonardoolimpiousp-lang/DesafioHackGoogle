/**
 * Leitura do stream NDJSON de POST /api/perguntar (contrato em lib/contracts.ts).
 * Robusto a linhas partidas entre pedaços do stream, a "\r\n" e a caracteres UTF-8 cortados ao meio.
 */
import type { PerguntarEvento } from "@/lib/contracts";

/** Acumula texto e devolve as linhas completas já recebidas. */
export function criarLeitorLinhas() {
  let resto = "";
  return {
    /** Recebe um pedaço de texto; devolve as linhas que ficaram completas. */
    empurrar(pedaco: string): string[] {
      resto += pedaco;
      const partes = resto.split("\n");
      resto = partes.pop() ?? "";
      return partes.map((l) => l.replace(/\r$/, "")).filter((l) => l.trim() !== "");
    },
    /** Fim do stream: devolve a última linha, se veio sem "\n" no final. */
    finalizar(): string[] {
      const ultima = resto.replace(/\r$/, "");
      resto = "";
      return ultima.trim() ? [ultima] : [];
    },
  };
}

const CODIGOS_ERRO = new Set(["sem_conexao", "limite", "interno", "entrada_invalida"]);

function ehObjeto(x: unknown): x is Record<string, unknown> {
  return typeof x === "object" && x !== null && !Array.isArray(x);
}

/** Valida a forma de um evento. Devolve null para JSON inválido ou evento desconhecido. */
export function interpretarLinha(linha: string): PerguntarEvento | null {
  let dado: unknown;
  try {
    dado = JSON.parse(linha);
  } catch {
    return null;
  }
  if (!ehObjeto(dado)) return null;
  switch (dado.type) {
    case "status":
      return typeof dado.mensagem === "string" ? { type: "status", mensagem: dado.mensagem } : null;
    case "delta":
      return typeof dado.texto === "string" ? { type: "delta", texto: dado.texto } : null;
    case "final": {
      const r = dado.resposta;
      if (
        !ehObjeto(r) ||
        typeof r.resposta !== "string" ||
        typeof r.consta_no_manual !== "boolean" ||
        !Array.isArray(r.citacoes)
      ) {
        return null;
      }
      const trechos = Array.isArray(dado.trechos) ? dado.trechos : [];
      return { type: "final", resposta: r as never, trechos: trechos as never };
    }
    case "erro": {
      const codigo = typeof dado.codigo === "string" && CODIGOS_ERRO.has(dado.codigo) ? dado.codigo : "interno";
      const mensagem = typeof dado.mensagem === "string" ? dado.mensagem : "";
      return { type: "erro", codigo: codigo as "interno", mensagem };
    }
    default:
      return null;
  }
}

/** Lê o corpo da resposta e entrega cada evento válido, na ordem. Linhas inválidas são ignoradas. */
export async function* lerEventos(corpo: ReadableStream<Uint8Array>): AsyncGenerator<PerguntarEvento> {
  const leitor = corpo.getReader();
  const decodificador = new TextDecoder("utf-8");
  const linhas = criarLeitorLinhas();
  try {
    while (true) {
      const { value, done } = await leitor.read();
      if (done) break;
      for (const l of linhas.empurrar(decodificador.decode(value, { stream: true }))) {
        const ev = interpretarLinha(l);
        if (ev) yield ev;
      }
    }
    for (const l of [...linhas.empurrar(decodificador.decode()), ...linhas.finalizar()]) {
      const ev = interpretarLinha(l);
      if (ev) yield ev;
    }
  } finally {
    leitor.releaseLock();
  }
}

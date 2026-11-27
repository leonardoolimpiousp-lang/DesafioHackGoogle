/**
 * Validação defensiva da resposta de POST /api/paciente (lib/contracts.ts).
 * A tela do paciente só mostra o que passou por aqui: pictograma fora da biblioteca vira null.
 */
import { NIVEIS_LINGUAGEM, PICTOGRAMAS, type BlocoPaciente, type PictogramaId, type TelaPaciente } from "../types";

function ehObjeto(x: unknown): x is Record<string, unknown> {
  return typeof x === "object" && x !== null;
}

function ehPictograma(x: unknown): x is PictogramaId {
  return typeof x === "string" && (PICTOGRAMAS as readonly string[]).includes(x);
}

export function validarTela(x: unknown): TelaPaciente | null {
  if (!ehObjeto(x)) return null;
  const { nivel, titulo, blocos, paginasFonte } = x;
  if (typeof nivel !== "string" || !(NIVEIS_LINGUAGEM as readonly string[]).includes(nivel)) return null;
  if (typeof titulo !== "string" || !titulo.trim()) return null;
  if (!Array.isArray(blocos) || !Array.isArray(paginasFonte)) return null;

  const blocosOk: BlocoPaciente[] = [];
  for (const b of blocos) {
    if (!ehObjeto(b) || typeof b.texto !== "string" || !b.texto.trim()) continue;
    blocosOk.push({ pictograma: ehPictograma(b.pictograma) ? b.pictograma : null, texto: b.texto.trim() });
  }
  if (blocosOk.length === 0) return null;

  const paginas = paginasFonte.filter((p): p is number => Number.isInteger(p) && p > 0);
  return {
    nivel: nivel as TelaPaciente["nivel"],
    titulo: titulo.trim(),
    blocos: blocosOk,
    paginasFonte: paginas,
  };
}

/** Lê o corpo de PacienteResponse. Devolve a tela ou a mensagem de erro para mostrar. */
export function lerRespostaPaciente(corpo: unknown): { tela: TelaPaciente } | { erro: string } {
  if (ehObjeto(corpo) && corpo.ok === false && typeof corpo.mensagem === "string" && corpo.mensagem.trim()) {
    return { erro: corpo.mensagem.trim() };
  }
  if (ehObjeto(corpo) && corpo.ok === true) {
    const tela = validarTela(corpo.tela);
    if (tela) return { tela };
  }
  return { erro: "A explicação chegou incompleta." };
}

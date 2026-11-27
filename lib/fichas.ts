/**
 * Acesso às fichas determinísticas (data/fichas.json, gerado pela ingestão).
 * Server-side e build-time. Não passa por IA.
 */
import fichasJson from "@/data/fichas.json";
import type { FichaVacina } from "./types";

const fichas = fichasJson as FichaVacina[];

export function listarFichas(): FichaVacina[] {
  return fichas;
}

export function obterFicha(slug: string): FichaVacina | undefined {
  return fichas.find((f) => f.slug === slug);
}

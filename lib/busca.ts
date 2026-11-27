/**
 * Busca de vacina por nome, sigla e apelidos (P0-1).
 * Tolerante a acento, caixa e erro de digitação. Sem dependências: roda no cliente.
 */
import type { FichaVacina } from "./types";

/** Só os campos de que a busca precisa (é o que vai para o cliente). */
export type ItemBusca = Pick<FichaVacina, "slug" | "nome" | "sigla" | "apelidos" | "publicos">;

export interface ResultadoBusca {
  item: ItemBusca;
  /** Quanto maior, melhor. */
  pontuacao: number;
  /** Termo da vacina que casou com a busca (nome, sigla ou apelido), para mostrar a correspondência. */
  casouCom: string;
}

/** Minúsculas, sem acento, só letras e dígitos separados por um espaço. */
export function normalizar(texto: string): string {
  return texto
    .normalize("NFD")
    .replace(/[̀-ͯ]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}

/** Distância de Damerau-Levenshtein (variante OSA: troca de letras vizinhas custa 1). */
export function distancia(a: string, b: string): number {
  if (a === b) return 0;
  if (!a.length) return b.length;
  if (!b.length) return a.length;
  const linhas = a.length + 1;
  const colunas = b.length + 1;
  const d: number[] = new Array(linhas * colunas).fill(0);
  const at = (i: number, j: number) => d[i * colunas + j] ?? 0;
  for (let i = 0; i < linhas; i++) d[i * colunas] = i;
  for (let j = 0; j < colunas; j++) d[j] = j;
  for (let i = 1; i < linhas; i++) {
    for (let j = 1; j < colunas; j++) {
      const custo = a[i - 1] === b[j - 1] ? 0 : 1;
      let v = Math.min(at(i - 1, j) + 1, at(i, j - 1) + 1, at(i - 1, j - 1) + custo);
      if (i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) {
        v = Math.min(v, at(i - 2, j - 2) + 1);
      }
      d[i * colunas + j] = v;
    }
  }
  return at(a.length, b.length);
}

/** Quantos erros aceitamos para um termo deste tamanho. Siglas curtas exigem grafia exata. */
function tolerancia(tamanho: number): number {
  if (tamanho < 4) return 0;
  if (tamanho < 7) return 1;
  return 2;
}

/**
 * Menor distância entre o termo e a palavra inteira ou o começo dela
 * (quem ainda está digitando "trpl" deve achar "triplice").
 */
function distanciaPalavra(termo: string, palavra: string): number {
  let melhor = distancia(termo, palavra);
  for (let n = termo.length - 1; n <= termo.length + 1; n++) {
    if (n > 0 && n < palavra.length) melhor = Math.min(melhor, distancia(termo, palavra.slice(0, n)));
  }
  return melhor;
}

/** Pontua um termo da busca contra um termo da vacina (ambos normalizados). 0 = não casou. */
function pontuarTermo(consulta: string, alvo: string): number {
  if (!consulta || !alvo) return 0;
  if (alvo === consulta) return 100;
  if (alvo.startsWith(consulta)) return 90;
  const palavras = alvo.split(" ");
  if (palavras.some((p) => p.startsWith(consulta))) return 80;
  if (alvo.includes(consulta)) return 70;

  // Cada palavra da consulta precisa casar com alguma palavra do alvo (prefixo ou erro tolerado).
  const tokens = consulta.split(" ");
  let erros = 0;
  for (const token of tokens) {
    if (palavras.some((p) => p.startsWith(token))) continue;
    const limite = tolerancia(token.length);
    if (limite === 0) return 0;
    const menor = Math.min(...palavras.map((p) => distanciaPalavra(token, p)));
    if (menor > limite) return 0;
    erros += menor;
  }
  return erros === 0 ? 65 : Math.max(10, 60 - erros * 10);
}

/**
 * Busca e ranqueia vacinas. Termo vazio devolve lista vazia
 * (a tela mostra a lista agrupada por público nesse caso).
 */
export function buscarVacinas(itens: ItemBusca[], termo: string, limite = 8): ResultadoBusca[] {
  const consulta = normalizar(termo);
  if (!consulta) return [];

  const resultados: ResultadoBusca[] = [];
  for (const item of itens) {
    const candidatos = [item.nome, item.sigla, ...item.apelidos].filter((c): c is string => Boolean(c));
    let melhor = 0;
    let casouCom = item.nome;
    for (const candidato of candidatos) {
      const p = pontuarTermo(consulta, normalizar(candidato));
      if (p > melhor) {
        melhor = p;
        casouCom = candidato;
      }
    }
    if (melhor > 0) resultados.push({ item, pontuacao: melhor, casouCom });
  }

  return resultados
    .sort((a, b) => b.pontuacao - a.pontuacao || a.item.nome.localeCompare(b.item.nome, "pt-BR"))
    .slice(0, limite);
}

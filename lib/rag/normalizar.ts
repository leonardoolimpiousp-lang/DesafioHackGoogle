/**
 * Normalização e tokenização em pt-BR para a busca lexical (BM25) e para o boost por vacina.
 * - minúsculas, sem acento, sem stopwords, radical leve (plural e sufixos comuns);
 * - siglas (SCR, VFA, BCG…) são preservadas: não viram stopword nem passam pelo radical.
 */

/** Siglas frequentes no manual. As siglas das fichas são somadas em tempo de execução pela busca. */
export const SIGLAS_CONHECIDAS: ReadonlySet<string> = new Set([
  "scr",
  "scrv",
  "vfa",
  "bcg",
  "vip",
  "vop",
  "vopb",
  "vorh",
  "dtp",
  "dtpa",
  "dt",
  "hpv",
  "hpv4",
  "hib",
  "vnc",
  "vnc10",
  "vnc13",
  "vpp23",
  "meningo",
  "menacwy",
  "pni",
  "crie",
  "esavi",
  "eapv",
  "sus",
  "ubs",
  "hiv",
  "rnds",
  "si-pni",
]);

const STOPWORDS: ReadonlySet<string> = new Set(
  (
    "a o as os um uma uns umas de da do das dos d em na no nas nos num numa por pelo pela pelos pelas " +
    "para pra pro com sem e ou que qual quais quanto quanta quantos quantas quando como onde se ao aos " +
    "e eh ser sao era foi esta estao estou esta tem ter tenho temos ha meu minha meus minhas seu sua seus suas " +
    "ele ela eles elas eu voce voces nos isso isto esse essa esses essas este estes estas aquele aquela " +
    "mais menos muito muita muitos muitas ja nao sim pode posso podem podemos devo deve devem fazer faz " +
    "tambem so ainda entao porque por que pq lhe lhes me te mim ti sobre ate apos"
  ).split(/\s+/),
);

/** Minúsculas e sem acentos/diacríticos. */
export function normalizar(texto: string): string {
  return texto.normalize("NFD").replace(/\p{M}+/gu, "").toLowerCase();
}

/** Sufixos tentados do mais longo para o mais curto; só remove se sobrar radical com 4+ letras. */
const SUFIXOS = [
  "acoes",
  "acao",
  "mente",
  "idades",
  "idade",
  "ivas",
  "ivos",
  "iva",
  "ivo",
  "oes",
  "ais",
  "eis",
  "ao",
  "ar",
  "er",
  "ir",
  "as",
  "os",
  "es",
  "a",
  "o",
  "e",
  "s",
];

/** Radical leve, suficiente para casar plural/singular e verbo/substantivo ("vacinar" ~ "vacinas"). */
export function radical(palavra: string): string {
  if (/\d/.test(palavra)) return palavra;
  for (const suf of SUFIXOS) {
    if (palavra.endsWith(suf) && palavra.length - suf.length >= 4) {
      return palavra.slice(0, palavra.length - suf.length);
    }
  }
  return palavra;
}

function ehSiglaOriginal(original: string, siglas: ReadonlySet<string>): boolean {
  const n = normalizar(original);
  if (SIGLAS_CONHECIDAS.has(n) || siglas.has(n)) return true;
  // Formas mistas típicas de sigla: "dTpa", "HPV4", "VNC10"
  return /^[a-z]+[A-Z][A-Za-z]*$/.test(original) || /^[A-Z]{2,}\d+$/.test(original);
}

/**
 * Tokeniza texto livre. Retorna tokens normalizados na ordem de ocorrência (com repetição).
 * @param siglasExtras siglas adicionais (minúsculas, sem acento), ex.: as das fichas.
 */
export function tokenizar(texto: string, siglasExtras: ReadonlySet<string> = new Set()): string[] {
  const tokens: string[] = [];
  // Mantém letras, dígitos e hífen interno (ex.: "si-pni", "covid-19").
  const brutos = texto.normalize("NFC").match(/[\p{L}\p{N}]+(?:-[\p{L}\p{N}]+)*/gu) ?? [];
  for (const bruto of brutos) {
    if (ehSiglaOriginal(bruto, siglasExtras)) {
      tokens.push(normalizar(bruto));
      continue;
    }
    // Palavras hifenizadas comuns ("contra-indicação") viram partes separadas.
    for (const parte of normalizar(bruto).split("-")) {
      if (!parte) continue;
      if (/^\d+$/.test(parte)) {
        tokens.push(parte);
        continue;
      }
      if (parte.length < 2 || STOPWORDS.has(parte)) continue;
      tokens.push(radical(parte));
    }
  }
  return tokens;
}

/** Divide texto em frases (ponto final, interrogação, exclamação ou quebra de linha). */
export function dividirFrases(texto: string): string[] {
  return texto
    .replace(/\s+\n/g, "\n")
    .split(/(?<=[.!?])\s+|\n+/u)
    .map((f) => f.trim())
    .filter((f) => f.length > 0);
}

/** Conta palavras de uma frase (sequências de letras/dígitos). */
export function contarPalavras(frase: string): number {
  return (frase.match(/[\p{L}\p{N}]+(?:[-'][\p{L}\p{N}]+)*/gu) ?? []).length;
}

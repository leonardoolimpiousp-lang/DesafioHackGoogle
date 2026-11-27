/** Funções puras de apresentação da resposta da IA e do feedback. */
import type { Citacao } from "@/lib/types";

/** "§ 12.2.12 · p. 204" ou "§ 12.2.12 · p. 203–206". */
export function rotuloCitacao(c: Pick<Citacao, "secao" | "pagina" | "paginaFim">): string {
  return `§ ${c.secao} · p. ${rotuloPaginas(c)}`;
}

export function rotuloPaginas(c: Pick<Citacao, "pagina" | "paginaFim">): string {
  return c.paginaFim && c.paginaFim !== c.pagina ? `${c.pagina}–${c.paginaFim}` : `${c.pagina}`;
}

/** Nome acessível do chip (design system §3.2). */
export function nomeAcessivelCitacao(c: Pick<Citacao, "secao" | "pagina" | "paginaFim">): string {
  const paginas =
    c.paginaFim && c.paginaFim !== c.pagina ? `páginas ${c.pagina} a ${c.paginaFim}` : `página ${c.pagina}`;
  return `Fonte: seção ${c.secao}, ${paginas} do manual. Abrir trecho`;
}

/**
 * Separa a primeira frase (exibida em negrito) do resto.
 * Só corta em ". ", "? " ou "! " seguido de letra maiúscula, para não quebrar
 * em "p. 204", "0,5 mL" ou "§ 12.2.12".
 */
export function separarPrimeiraFrase(texto: string): { primeira: string; resto: string } {
  const limpo = texto.trim();
  const m = /[.!?](?=\s+[A-ZÁÉÍÓÚÂÊÔÃÕÀÇ])/u.exec(limpo);
  if (!m) return { primeira: limpo, resto: "" };
  const corte = m.index + 1;
  return { primeira: limpo.slice(0, corte), resto: limpo.slice(corte).trim() };
}

/** Junta cada citação ao seu trecho original (vindo em `trechos` do evento final). */
export function anexarTrechos(citacoes: Citacao[], trechos: Citacao[]): Citacao[] {
  return citacoes.map((c) => {
    if (c.trecho) return c;
    const achado =
      trechos.find((t) => c.chunkId && t.chunkId === c.chunkId) ??
      trechos.find((t) => t.secao === c.secao && t.pagina === c.pagina);
    return achado?.trecho ? { ...c, trecho: achado.trecho } : c;
  });
}

/** Remove citações repetidas (mesma seção e páginas). */
export function citacoesUnicas(citacoes: Citacao[]): Citacao[] {
  const vistas = new Set<string>();
  return citacoes.filter((c) => {
    const chave = `${c.secao}|${c.pagina}|${c.paginaFim ?? ""}`;
    if (vistas.has(chave)) return false;
    vistas.add(chave);
    return true;
  });
}

/** SHA-256 em hexadecimal, via Web Crypto. Usado para o feedback: nunca enviamos o texto da pergunta. */
export async function hashPergunta(pergunta: string): Promise<string> {
  const dados = new TextEncoder().encode(pergunta.trim().toLowerCase());
  const digest = await crypto.subtle.digest("SHA-256", dados);
  return Array.from(new Uint8Array(digest), (b) => b.toString(16).padStart(2, "0")).join("");
}

/**
 * Monta o cartão pós-vacina (P0-5) de forma determinística, sem IA.
 *
 * - "normal": só existe quando o manual detalha a evolução esperada daquela vacina.
 *   No capítulo 12, só a BCG tem isso (§ 12.2.1, p. 181). Demais vacinas → null, e a UI mostra
 *   "Pergunte ao profissional que aplicou a vacina".
 * - "alarme": orientações gerais fixas (lib/paciente/orientacoes.ts).
 * - "proximaDose": preenchida pelo profissional (ou pela carteira). Nunca calculada aqui.
 */
import type { CartaoPosVacina, FichaVacina } from "../types";
import { ehDataIso } from "./formatar";
import {
  ORIENTACOES_ALARME,
  ORIENTACOES_ESPERA,
  ORIENTACOES_RETORNO,
  paginasDe,
  paraBlocos,
  type OrientacaoFixa,
} from "./orientacoes";

/**
 * Evolução normal descrita no manual, por slug da ficha.
 * BCG: § 12.2.1, "Procedimentos específicos após a administração da vacina BCG", p. 181 (PDF 182).
 */
export const NORMAL_POR_VACINA: Readonly<Record<string, readonly OrientacaoFixa[]>> = {
  bcg: [
    // p. 181: "Imediatamente após a injeção da vacina BCG, aparece, no local, uma pápula de aspecto
    // esbranquiçado e poroso (semelhante à casca de laranja), com bordas bem nítidas e delimitadas."
    {
      pictograma: "inchaco",
      texto: "Logo depois da vacina, aparece uma bolinha branca no local.",
      secao: "12.2.1",
      pagina: 181,
    },
    // p. 181: "Não realize compressão mecânica sobre a pápula, pois ela desaparecerá posteriormente."
    {
      pictograma: null,
      texto: "Não aperte a bolinha. Ela some sozinha.",
      secao: "12.2.1",
      pagina: 181,
    },
    // p. 181: "3 a 4 semanas após a administração surge um nódulo (caroço) no local."
    {
      pictograma: null,
      texto: "Depois de 3 a 4 semanas, surge um caroço no local.",
      secao: "12.2.1",
      pagina: 181,
    },
    // p. 181: "Entre 4 e 5 semanas, o nódulo evolui para uma pústula (ferida com pus)."
    {
      pictograma: null,
      texto: "Entre 4 e 5 semanas, o caroço vira uma ferida com pus.",
      secao: "12.2.1",
      pagina: 181,
    },
    // p. 181: "Em seguida, evolui para uma úlcera (ferida aberta) de 4 a 10 mm de diâmetro."
    {
      pictograma: null,
      texto: "Depois vira uma ferida aberta pequena, de 4 a 10 mm.",
      secao: "12.2.1",
      pagina: 181,
    },
    // p. 181: "Entre 6 e 12 semanas, finalmente forma-se uma crosta (ferida com casca, em processo
    // de cicatrização)."
    {
      pictograma: null,
      texto: "Entre 6 e 12 semanas, forma uma casca e a ferida cicatriza.",
      secao: "12.2.1",
      pagina: 181,
    },
    // p. 181: "não cubra a úlcera que resulta da evolução normal da lesão vacinal; não faça uso de
    // compressas; o local deve ser sempre limpo com água e sabão; NÃO colocar qualquer medicamento
    // nem realizar curativo."
    {
      pictograma: null,
      texto: "Não cubra a ferida e não use compressas.",
      secao: "12.2.1",
      pagina: 181,
    },
    {
      pictograma: null,
      texto: "Limpe o local só com água e sabão.",
      secao: "12.2.1",
      pagina: 181,
    },
    {
      pictograma: null,
      texto: "Não passe remédio e não faça curativo.",
      secao: "12.2.1",
      pagina: 181,
    },
    // p. 181: "Algumas crianças podem não desenvolver a cicatriz vacinal. Nessa situação, a
    // revacinação NÃO está indicada."
    {
      pictograma: null,
      texto: "Algumas crianças não ficam com marca. Não precisa vacinar de novo.",
      secao: "12.2.1",
      pagina: 181,
    },
  ],
};

export type ProximaDose = NonNullable<CartaoPosVacina["proximaDose"]>;

/** Monta o cartão a partir da ficha. Mesma entrada → mesma saída. */
export function montarCartao(
  ficha: Pick<FichaVacina, "slug">,
  proximaDose: ProximaDose | null = null,
): CartaoPosVacina {
  const normal = NORMAL_POR_VACINA[ficha.slug] ?? null;
  const paginas = [
    ...paginasDe(ORIENTACOES_ESPERA),
    ...(normal ? paginasDe(normal) : []),
    ...paginasDe(ORIENTACOES_ALARME),
    ...paginasDe(ORIENTACOES_RETORNO),
  ];
  return {
    vacinaSlug: ficha.slug,
    normal: normal ? paraBlocos(normal) : null,
    alarme: paraBlocos(ORIENTACOES_ALARME),
    proximaDose,
    paginasFonte: [...new Set(paginas)].sort((a, b) => a - b),
  };
}

/**
 * Normaliza o que o profissional digitou no formulário.
 * - Rótulo vazio → sem próxima dose (null), mesmo com data.
 * - Data vazia → próxima dose sem data.
 * - Data em formato inválido → erro (a data nunca é ajustada nem estimada).
 */
export function lerProximaDose(rotulo: string, data: string): ProximaDose | null {
  const r = rotulo.trim();
  const d = data.trim();
  if (!r) return null;
  if (!d) return { rotulo: r };
  if (!ehDataIso(d)) throw new Error(`Data da próxima dose inválida: ${d}`);
  return { rotulo: r, data: d };
}

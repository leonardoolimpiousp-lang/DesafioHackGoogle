/**
 * Orientações FIXAS gerais do cartão pós-vacina (P0-5).
 *
 * Regras:
 * - Cada frase diz apenas o que o manual diz, em versão curta para o paciente (até 15 palavras).
 * - Cada item traz seção e página IMPRESSA do Manual de Normas e Procedimentos para Vacinação (2024).
 * - Acima de cada item está, em comentário, o trecho do manual que sustenta a frase.
 * - Não passa por IA. Mudar um texto aqui = reler a página do manual.
 *
 * Páginas conferidas no PDF: impressa 83 = PDF 84; 84 = PDF 85; 272 = PDF 273; 287 = PDF 288.
 */
import type { BlocoPaciente } from "../types";

export interface OrientacaoFixa extends BlocoPaciente {
  /** Seção, quadro ou apêndice do manual */
  secao: string;
  /** Página impressa */
  pagina: number;
}

/** Logo depois da vacina, ainda na unidade (risco de desmaio). */
export const ORIENTACOES_ESPERA: readonly OrientacaoFixa[] = [
  // p. 84, §7.7 Prevenção de quedas: "Síncope/desmaio (antes da administração da vacina até
  // 15 minutos após a vacinação), devendo-se posicionar o usuário sentado ou deitado durante o
  // procedimento e mantê-lo sentado por 15 minutos após essa situação."
  {
    pictograma: "aguardar",
    texto: "Desmaio pode acontecer até 15 minutos depois da vacina.",
    secao: "7.7",
    pagina: 84,
  },
  // p. 84, §7.7 (mesmo trecho acima): "posicionar o usuário sentado ou deitado".
  {
    pictograma: "desmaio",
    texto: "Se sentir tontura, fique sentado ou deitado.",
    secao: "7.7",
    pagina: 84,
  },
  // p. 84, §7.7: "os usuários podem reagir antecipadamente à aplicação de qualquer
  // imunobiológico. Essas reações não estão relacionadas ao imunobiológico, mas ao medo da injeção."
  {
    pictograma: null,
    texto: "Essa tontura vem do medo da agulha, não da vacina.",
    secao: "7.7",
    pagina: 84,
  },
];

/** Bloco "Procure a UBS ou um serviço de saúde se…". */
export const ORIENTACOES_ALARME: readonly OrientacaoFixa[] = [
  // p. 287, Apêndice B – Anafilaxia, Seção B: "Manter o usuário em posição supina [...], a menos
  // que ele apresente dificuldade respiratória."
  {
    pictograma: "falta-ar",
    texto: "Falta de ar ou dificuldade para respirar.",
    secao: "Apêndice B",
    pagina: 287,
  },
  // p. 287, Apêndice B, Seção A: "Tratamento de manifestações sistêmicas moderadas: incluem
  // prurido, eritema, urticária leve e angioedema."
  {
    pictograma: "alergia",
    texto: "Coceira, vermelhidão ou placas pelo corpo.",
    secao: "Apêndice B",
    pagina: 287,
  },
  // p. 287, Apêndice B, Seção A, a): "Caso o prurido e o inchaço se limitarem ao local da injeção
  // [...], observar o paciente por pelo menos quatro horas para verificar o desenvolvimento de
  // sintomas generalizados."
  {
    pictograma: "inchaco",
    texto: "Inchaço que se espalha pelo corpo.",
    secao: "Apêndice B",
    pagina: 287,
  },
  // p. 287, Apêndice B: "Em virtude do risco de vida, uma reação anafilática deve ser prontamente
  // tratada." e Seção A, c): "acionar o sistema médico de emergência (por exemplo, Samu 192,
  // Corpo de Bombeiros – 193)".
  {
    pictograma: "alarme",
    texto: "Reação alérgica forte é urgente. Ligue 192, o Samu.",
    secao: "Apêndice B",
    pagina: 287,
  },
  // p. 272, Glossário, "Choque ou reação anafilática (anafilaxia)": "Reações que envolvem o trato
  // respiratório nas primeiras duas horas após qualquer vacinação, sendo mais frequentes nos
  // primeiros 30 minutos."
  {
    pictograma: null,
    texto: "A reação alérgica forte costuma aparecer nas primeiras 2 horas.",
    secao: "Glossário",
    pagina: 272,
  },
  // p. 84, §7.6, Dica: "Orientar sempre o usuário sobre a possibilidade de ocorrência de eventos
  // supostamente atribuíveis à vacinação ou à imunização e, sempre que necessário, retornar ao serviço."
  {
    pictograma: "retorno",
    texto: "Se tiver alguma reação depois da vacina, volte à unidade de saúde.",
    secao: "7.6",
    pagina: 84,
  },
];

/** Bloco "Sua próxima dose" (a data vem do profissional, nunca daqui). */
export const ORIENTACOES_RETORNO: readonly OrientacaoFixa[] = [
  // p. 83, Quadro 9 – Os 12 certos da vacinação, "12. Aprazamento certo": "Calcular e registrar,
  // de forma legível e a lápis, no cartão de vacinação [...] a data das próximas doses".
  {
    pictograma: "calendario",
    texto: "A data da próxima dose fica anotada a lápis no seu cartão de vacinação.",
    secao: "Quadro 9",
    pagina: 83,
  },
  // p. 83, Quadro 9, "12. Aprazamento certo": "orientando a pessoa de forma clara sobre a
  // importância do seu retorno."
  {
    pictograma: "retorno",
    texto: "É importante voltar na data marcada.",
    secao: "Quadro 9",
    pagina: 83,
  },
  // p. 84, §7.6, Dica: "Orientar o usuário quanto à importância de guardar e preservar o cartão
  // de vacinação."
  {
    pictograma: null,
    texto: "Guarde bem o seu cartão de vacinação.",
    secao: "7.6",
    pagina: 84,
  },
];

/** Páginas impressas usadas por uma lista de orientações. */
export function paginasDe(lista: readonly OrientacaoFixa[]): number[] {
  return lista.map((o) => o.pagina);
}

/** Remove os metadados de fonte e devolve só o que a tela mostra. */
export function paraBlocos(lista: readonly OrientacaoFixa[]): BlocoPaciente[] {
  return lista.map(({ pictograma, texto }) => ({ pictograma, texto }));
}

/** Erro tipado do pipeline, com o código que vai no evento "erro" do NDJSON. */
export type CodigoErro = "sem_conexao" | "limite" | "interno" | "entrada_invalida";

export const MENSAGEM_ERRO: Record<CodigoErro, string> = {
  sem_conexao: "Não foi possível consultar agora. Verifique a conexão e tente de novo.",
  limite: "Muitas consultas no momento. Tente de novo em instantes.",
  interno: "Ocorreu um erro ao consultar o manual.",
  entrada_invalida: "Escreva uma pergunta de 1 a 500 caracteres.",
};

export class ErroRAG extends Error {
  constructor(
    public readonly codigo: CodigoErro,
    options?: { cause?: unknown; mensagem?: string },
  ) {
    super(options?.mensagem ?? MENSAGEM_ERRO[codigo], { cause: options?.cause });
    this.name = "ErroRAG";
  }
}

/** Converte erros do SDK/rede em ErroRAG. */
export function classificarErro(e: unknown): ErroRAG {
  if (e instanceof ErroRAG) return e;
  const status =
    typeof e === "object" && e !== null && "status" in e ? Number((e as { status: unknown }).status) : NaN;
  const nome = e instanceof Error ? e.name : "";
  const msg = e instanceof Error ? e.message : String(e);
  if (status === 429 || /RESOURCE_EXHAUSTED|quota|rate limit/i.test(msg)) {
    return new ErroRAG("limite", { cause: e });
  }
  if (
    nome === "AbortError" ||
    nome === "TimeoutError" ||
    /fetch failed|ECONNRESET|ENOTFOUND|ETIMEDOUT|network|timed? ?out|aborted/i.test(msg)
  ) {
    return new ErroRAG("sem_conexao", { cause: e });
  }
  return new ErroRAG("interno", { cause: e });
}

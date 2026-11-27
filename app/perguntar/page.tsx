import type { Metadata } from "next";
import Link from "next/link";
import { obterFicha } from "@/lib/fichas";
import { normalizar } from "@/lib/busca";
import PerguntaForm, { LIMITE_PERGUNTA } from "@/components/profissional/PerguntaForm";
import AiAnswer from "@/components/ui/AiAnswer";
import { IconeVoltar } from "@/components/profissional/Icones";
import styles from "./page.module.css";

export const metadata: Metadata = { title: "Pergunta ao manual" };

type Props = { searchParams: Promise<{ [chave: string]: string | string[] | undefined }> };

function primeiro(v: string | string[] | undefined): string {
  return (Array.isArray(v) ? v[0] : v)?.trim() ?? "";
}

/**
 * Quando a pergunta vem de uma ficha e não cita a vacina, acrescenta o nome dela
 * para a busca no manual ter contexto. O texto enviado é mostrado na tela.
 */
function montarPergunta(q: string, slug: string): { pergunta: string; vacina?: { slug: string; nome: string } } {
  const texto = q.slice(0, LIMITE_PERGUNTA);
  const ficha = slug ? obterFicha(slug) : undefined;
  if (!ficha || !texto) return { pergunta: texto };
  const vacina = { slug: ficha.slug, nome: ficha.nome };
  const alvo = ` ${normalizar(texto)} `;
  const citaVacina = [ficha.nome, ficha.sigla, ...ficha.apelidos]
    .filter((t): t is string => Boolean(t))
    .some((t) => alvo.includes(` ${normalizar(t)} `));
  const nome = ficha.nome.replace(/^Vacina /, "vacina ");
  return { pergunta: citaVacina ? texto : `Sobre a ${nome}: ${texto}`, vacina };
}

export default async function PaginaPerguntar({ searchParams }: Props) {
  const params = await searchParams;
  const q = primeiro(params.q);
  const { pergunta, vacina } = montarPergunta(q, primeiro(params.vacina));

  return (
    <div className={styles.pagina}>
      <Link href={vacina ? `/vacinas/${vacina.slug}` : "/"} className={styles.voltar}>
        <IconeVoltar />
        {vacina ? "Voltar para a ficha" : "Voltar para a busca"}
      </Link>
      <h1>Pergunta ao manual</h1>

      {pergunta ? (
        <>
          <div className={styles.pergunta}>
            <p className={styles.perguntaRotulo}>Sua pergunta</p>
            <p className={styles.perguntaTexto}>{pergunta}</p>
          </div>
          <AiAnswer key={pergunta} pergunta={pergunta} />
          <details className={styles.outra}>
            <summary>Fazer outra pergunta</summary>
            <PerguntaForm rotulo="Nova pergunta" {...(vacina ? { vacina } : {})} />
          </details>
        </>
      ) : (
        <>
          <p>
            Escreva a dúvida como perguntaria a uma colega. A resposta vem só do manual, com seção e página. Se o
            manual não trouxer a informação, o VacinAI avisa em vez de inventar.
          </p>
          <div className={styles.vazio}>
            <PerguntaForm {...(vacina ? { vacina } : {})} />
          </div>
        </>
      )}
    </div>
  );
}

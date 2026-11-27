/**
 * Ficha da vacina (design system §3.3). Server Component: tudo vem de data/fichas.json, sem IA.
 * Campo com consta:false vira o bloco âmbar "Não consta no manual" — nunca vazio, nunca gerado.
 */
import Link from "next/link";
import type { CampoFicha, FichaVacina } from "@/lib/types";
import { ROTULO_CAMPO } from "@/lib/types";
import { urlPaciente } from "@/lib/handoff";
import CitationChip from "./CitationChip";
import PerguntaForm from "@/components/profissional/PerguntaForm";
import { IconeAlerta, IconeLivroDuvida, IconeTela, IconeVoltar } from "@/components/profissional/Icones";
import styles from "./VaccineSheet.module.css";

/** Ordem do design system §3.3, com indicação+idade mínima e apresentação+composição agrupadas. */
const SECOES: { titulo: string; campos: CampoFicha[] }[] = [
  { titulo: "Indicação e idade mínima", campos: ["indicacao", "idadeMinima"] },
  { titulo: ROTULO_CAMPO.esquema, campos: ["esquema"] },
  { titulo: ROTULO_CAMPO.contraindicacoes, campos: ["contraindicacoes"] },
  { titulo: ROTULO_CAMPO.precaucoes, campos: ["precaucoes"] },
  { titulo: ROTULO_CAMPO.via, campos: ["via"] },
  { titulo: ROTULO_CAMPO.conservacao, campos: ["conservacao"] },
  { titulo: ROTULO_CAMPO.preparo, campos: ["preparo"] },
  { titulo: ROTULO_CAMPO.simultaneidade, campos: ["simultaneidade"] },
  { titulo: ROTULO_CAMPO.aposAdministracao, campos: ["aposAdministracao"] },
  { titulo: "Apresentação e composição", campos: ["apresentacao", "composicao"] },
];

export default function VaccineSheet({ ficha }: { ficha: FichaVacina }) {
  return (
    <article className={styles.ficha} aria-labelledby="nome-vacina">
      <Link href="/" className={styles.voltar}>
        <IconeVoltar />
        Voltar para a busca
      </Link>

      <header className={styles.cabecalho}>
        <h1 id="nome-vacina" className={styles.nome}>
          {ficha.nome}
        </h1>
        <div className={styles.meta}>
          {ficha.sigla && (
            <span className={styles.sigla}>
              <span className="visually-hidden">Sigla: </span>
              {ficha.sigla}
            </span>
          )}
          <CitationChip citacao={{ secao: ficha.secao, pagina: ficha.paginaIni, paginaFim: ficha.paginaFim }} />
        </div>
        <p className={styles.aviso}>
          Conteúdo extraído do Manual de Normas e Procedimentos para Vacinação (versão {ficha.versao}). Em caso de
          divergência, vale o Calendário Nacional de Vacinação vigente.
        </p>
      </header>

      <h2 className="visually-hidden">Ficha técnica</h2>
      {SECOES.map((secao) => {
        const alerta = secao.campos.includes("contraindicacoes");
        const agrupado = secao.campos.length > 1;
        return (
          <section
            key={secao.titulo}
            className={`${styles.secao} ${alerta ? styles.alerta : ""}`}
            aria-labelledby={`campo-${secao.campos[0]}`}
          >
            <h3 id={`campo-${secao.campos[0]}`} className={styles.titulo}>
              {alerta && <IconeAlerta className={styles.iconeAlerta} />}
              {secao.titulo}
            </h3>
            {secao.campos.map((campo) => (
              <Campo key={campo} ficha={ficha} campo={campo} comSubtitulo={agrupado} />
            ))}
          </section>
        );
      })}

      <section className={styles.perguntar} aria-label="Perguntar sobre esta vacina">
        <PerguntaForm rotulo="Perguntar sobre esta vacina" vacina={{ slug: ficha.slug, nome: ficha.nome }} />
      </section>

      <div className={styles.rodape}>
        <Link href={urlPaciente({ tipo: "ficha", slug: ficha.slug })} className={`btn btn-primary ${styles.paciente}`}>
          <IconeTela />
          Mostrar ao paciente
        </Link>
      </div>
    </article>
  );
}

function Campo({ ficha, campo, comSubtitulo }: { ficha: FichaVacina; campo: CampoFicha; comSubtitulo: boolean }) {
  const valor = ficha.campos[campo];
  return (
    <div className={styles.campo}>
      {comSubtitulo && <h4 className={styles.subtitulo}>{ROTULO_CAMPO[campo]}</h4>}
      {valor.consta ? (
        <>
          <p className={styles.texto}>{valor.texto}</p>
          <div className={styles.fonte}>
            <CitationChip citacao={valor.citacao} />
          </div>
        </>
      ) : (
        <div className={styles.naoConsta}>
          <IconeLivroDuvida className={styles.iconeNaoConsta} />
          <p>
            <strong>Não consta no manual.</strong> A seção {ficha.secao} não traz informação sobre &ldquo;
            {ROTULO_CAMPO[campo]}&rdquo; para esta vacina.
          </p>
        </div>
      )}
    </div>
  );
}

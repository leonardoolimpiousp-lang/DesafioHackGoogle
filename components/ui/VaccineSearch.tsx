"use client";

/**
 * Busca de vacina (design system §3.1). Padrão ARIA combobox com listbox em linha:
 * setas movem a opção ativa, Enter abre a ficha, Esc fecha a lista e, na segunda vez, limpa o campo.
 * Campo vazio: lista de todas as vacinas agrupadas por público (links, funciona sem JS).
 */
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useId, useMemo, useState, type KeyboardEvent, type ReactNode } from "react";
import type { Publico } from "@/lib/types";
import { buscarVacinas, normalizar, type ItemBusca } from "@/lib/busca";
import { IconeBusca } from "@/components/profissional/Icones";
import styles from "./VaccineSearch.module.css";

const GRUPOS: { publico: Publico; rotulo: string }[] = [
  { publico: "crianca", rotulo: "Criança" },
  { publico: "adolescente", rotulo: "Adolescente" },
  { publico: "adulto", rotulo: "Adulto" },
  { publico: "gestante", rotulo: "Gestante" },
  { publico: "idoso", rotulo: "Idoso" },
];

interface Props {
  itens: ItemBusca[];
  /** Conteúdo exibido entre os resultados e a lista por público (ex.: campo de pergunta livre). */
  complemento?: ReactNode;
}

export default function VaccineSearch({ itens, complemento }: Props) {
  const router = useRouter();
  const id = useId();
  const listboxId = `${id}-lista`;
  const dicaId = `${id}-dica`;
  const [termo, setTermo] = useState("");
  const [aberta, setAberta] = useState(true);
  const [ativo, setAtivo] = useState(-1);

  const resultados = useMemo(() => buscarVacinas(itens, termo), [itens, termo]);
  const temTermo = termo.trim() !== "";
  const listaVisivel = temTermo && aberta && resultados.length > 0;
  const idOpcao = (i: number) => `${id}-opcao-${i}`;

  function abrirFicha(slug: string) {
    router.push(`/vacinas/${slug}`);
  }

  function aoTeclar(e: KeyboardEvent<HTMLInputElement>) {
    switch (e.key) {
      case "ArrowDown":
        if (!temTermo || !resultados.length) return;
        e.preventDefault();
        setAberta(true);
        setAtivo((a) => (a + 1) % resultados.length);
        break;
      case "ArrowUp":
        if (!temTermo || !resultados.length) return;
        e.preventDefault();
        setAberta(true);
        setAtivo((a) => (a <= 0 ? resultados.length - 1 : a - 1));
        break;
      case "Enter": {
        const escolhido = resultados[ativo >= 0 ? ativo : 0];
        if (temTermo && escolhido) {
          e.preventDefault();
          abrirFicha(escolhido.item.slug);
        }
        break;
      }
      case "Escape":
        e.preventDefault();
        if (listaVisivel) {
          setAberta(false);
          setAtivo(-1);
        } else {
          setTermo("");
          setAberta(true);
          setAtivo(-1);
        }
        break;
    }
  }

  const mensagemStatus = !temTermo
    ? ""
    : resultados.length === 0
      ? `Não encontramos '${termo.trim()}' no manual. Confira a grafia ou procure pela doença.`
      : resultados.length === 1
        ? "1 vacina encontrada. Use as setas para escolher e Enter para abrir."
        : `${resultados.length} vacinas encontradas. Use as setas para escolher e Enter para abrir.`;

  return (
    <div className={styles.busca}>
      <label htmlFor={`${id}-campo`} className={styles.rotulo}>
        Buscar vacina
      </label>
      <p id={dicaId} className={styles.dica}>
        Nome, sigla ou doença. Ex.: tríplice viral, SCR, sarampo
      </p>
      <div className={styles.campoCaixa}>
        <IconeBusca className={styles.iconeCampo} />
        <input
          id={`${id}-campo`}
          className={styles.campo}
          type="text"
          role="combobox"
          autoComplete="off"
          autoCapitalize="none"
          spellCheck={false}
          enterKeyHint="search"
          aria-autocomplete="list"
          aria-expanded={listaVisivel}
          aria-controls={listboxId}
          aria-describedby={dicaId}
          aria-activedescendant={listaVisivel && ativo >= 0 ? idOpcao(ativo) : undefined}
          value={termo}
          onChange={(e) => {
            setTermo(e.target.value);
            setAberta(true);
            setAtivo(-1);
          }}
          onKeyDown={aoTeclar}
        />
      </div>

      <p className="visually-hidden" role="status" aria-live="polite">
        {mensagemStatus}
      </p>

      <ul id={listboxId} role="listbox" aria-label="Vacinas encontradas" className={styles.lista} hidden={!listaVisivel}>
        {listaVisivel &&
          resultados.map((r, i) => {
            const mostrarCorrespondencia =
              normalizar(r.casouCom) !== normalizar(r.item.nome) && normalizar(r.casouCom) !== normalizar(r.item.sigla ?? "");
            return (
              <li
                key={r.item.slug}
                id={idOpcao(i)}
                role="option"
                aria-selected={i === ativo}
                className={styles.opcao}
                // mantém o foco no campo ao clicar
                onMouseDown={(e) => e.preventDefault()}
                onClick={() => abrirFicha(r.item.slug)}
                onMouseMove={() => setAtivo(i)}
              >
                <span className={styles.opcaoNome}>{r.item.nome}</span>
                {(r.item.sigla || mostrarCorrespondencia) && (
                  <span className={styles.opcaoDetalhe}>
                    {r.item.sigla}
                    {r.item.sigla && mostrarCorrespondencia ? " · " : ""}
                    {mostrarCorrespondencia ? `corresponde a “${r.casouCom}”` : ""}
                  </span>
                )}
              </li>
            );
          })}
      </ul>

      {temTermo && resultados.length === 0 && (
        <p className={styles.semResultado}>
          Não encontramos &lsquo;{termo.trim()}&rsquo; no manual. Confira a grafia ou procure pela doença.
        </p>
      )}

      {complemento}

      {!temTermo && <ListaPorPublico itens={itens} />}
    </div>
  );
}

function ListaPorPublico({ itens }: { itens: ItemBusca[] }) {
  if (!itens.length) {
    return <p className={styles.semResultado}>Nenhuma ficha de vacina disponível ainda.</p>;
  }
  const ordenar = (a: ItemBusca, b: ItemBusca) => a.nome.localeCompare(b.nome, "pt-BR");
  return (
    <nav aria-labelledby="todas-vacinas" className={styles.todas}>
      <h2 id="todas-vacinas" className={styles.todasTitulo}>
        Vacinas do manual por público
      </h2>
      {GRUPOS.map(({ publico, rotulo }) => {
        const doGrupo = itens.filter((i) => i.publicos.includes(publico)).sort(ordenar);
        if (!doGrupo.length) return null;
        return (
          <section key={publico} className={styles.grupo} aria-labelledby={`grupo-${publico}`}>
            <h3 id={`grupo-${publico}`} className={styles.grupoTitulo}>
              {rotulo} <span className={styles.contagem}>({doGrupo.length})</span>
            </h3>
            <ul className={styles.grupoLista}>
              {doGrupo.map((i) => (
                <li key={i.slug}>
                  <Link href={`/vacinas/${i.slug}`} className={styles.link}>
                    <span>{i.nome}</span>
                    {i.sigla && <span className={styles.opcaoDetalhe}>{i.sigla}</span>}
                  </Link>
                </li>
              ))}
            </ul>
          </section>
        );
      })}
    </nav>
  );
}

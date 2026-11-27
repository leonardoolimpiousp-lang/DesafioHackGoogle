"use client";

/**
 * Chip de citação (design system §3.2): botão "§ 12.2.12 · p. 204" que abre o trecho original
 * numa folha lateral (<dialog> modal). Esc fecha; o foco volta ao chip.
 */
import { useId, useRef } from "react";
import type { Citacao } from "@/lib/types";
import { DOCUMENTO_MANUAL } from "@/lib/types";
import { IconeFechar } from "@/components/profissional/Icones";
import { nomeAcessivelCitacao, rotuloCitacao, rotuloPaginas } from "@/components/profissional/resposta";
import styles from "./CitationChip.module.css";

export default function CitationChip({ citacao }: { citacao: Citacao }) {
  const dialogo = useRef<HTMLDialogElement>(null);
  const chip = useRef<HTMLButtonElement>(null);
  const tituloId = useId();

  function abrir() {
    dialogo.current?.showModal();
  }

  function fechar() {
    dialogo.current?.close();
  }

  return (
    <>
      <button
        ref={chip}
        type="button"
        className={styles.chip}
        aria-label={nomeAcessivelCitacao(citacao)}
        aria-haspopup="dialog"
        onClick={abrir}
      >
        <span className={styles.rotulo}>{rotuloCitacao(citacao)}</span>
      </button>

      <dialog
        ref={dialogo}
        className={styles.folha}
        aria-labelledby={tituloId}
        onClose={() => chip.current?.focus()}
        onClick={(e) => {
          // clique no fundo escurecido (fora da folha) fecha
          if (e.target === e.currentTarget) fechar();
        }}
      >
        <div className={styles.conteudo}>
          <div className={styles.topo}>
            <h2 id={tituloId} className={styles.titulo}>
              Trecho do manual
            </h2>
            <button type="button" className={styles.fechar} onClick={fechar} autoFocus>
              <IconeFechar />
              <span>Fechar</span>
            </button>
          </div>
          <p className={styles.referencia}>
            <span className="mono">{rotuloCitacao(citacao)}</span>
            <br />
            Seção {citacao.secao}, p. {rotuloPaginas(citacao)} — {DOCUMENTO_MANUAL.titulo}
          </p>
          {citacao.trecho ? (
            <blockquote className={styles.trecho}>{citacao.trecho}</blockquote>
          ) : (
            <p className={styles.semTrecho}>
              O trecho original não veio junto desta citação. Confira no manual impresso: seção {citacao.secao}, p.{" "}
              {rotuloPaginas(citacao)}.
            </p>
          )}
        </div>
      </dialog>
    </>
  );
}

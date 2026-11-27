"use client";
/**
 * Folha "Mostrar ao paciente" (design system §3.7, P0-4).
 * Tela inteira, letra grande, pictogramas e botão "Ouvir". Esc ou "Voltar para o profissional" fecham.
 * Ao abrir, o foco vai para o título. O foco fica preso na folha enquanto ela está aberta.
 */
import { useEffect, useId, useRef, type KeyboardEvent, type ReactNode } from "react";
import { ListaBlocos } from "@/components/paciente/ListaBlocos";
import { coletarTextos, useLeituraEmVoz, useSuportaVoz } from "@/components/paciente/useLeituraEmVoz";
import { formatarPaginas } from "@/lib/paciente/formatar";
import type { BlocoPaciente } from "@/lib/types";
import styles from "./PatientView.module.css";

interface PatientViewProps {
  titulo: string;
  /** Linha abaixo do título (ex.: nome da vacina) */
  subtitulo?: string;
  blocos?: readonly BlocoPaciente[];
  /** Páginas impressas do manual para o rodapé */
  paginasFonte?: readonly number[];
  onVoltar: () => void;
  /** Controles logo abaixo do topo (ex.: seletor de nível) */
  controles?: ReactNode;
  /** Conteúdo depois dos blocos (ex.: cartão de alarme, estado de erro) */
  children?: ReactNode;
  /** true enquanto o conteúdo está sendo (re)carregado */
  ocupado?: boolean;
}

const SEM_BLOCOS: readonly BlocoPaciente[] = [];

const FOCAVEIS =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

export function PatientView({
  titulo,
  subtitulo,
  blocos = SEM_BLOCOS,
  paginasFonte = [],
  onVoltar,
  controles,
  children,
  ocupado = false,
}: PatientViewProps) {
  const idTitulo = useId();
  const folha = useRef<HTMLDivElement>(null);
  const conteudo = useRef<HTMLDivElement>(null);
  const tituloRef = useRef<HTMLHeadingElement>(null);
  const suportaVoz = useSuportaVoz();
  const { estado, ler, pausar, retomar, parar } = useLeituraEmVoz();

  // Foco no título ao abrir (só na montagem: trocar o nível não mexe no foco nem na rolagem).
  useEffect(() => {
    tituloRef.current?.focus({ preventScroll: true });
  }, []);

  // Conteúdo mudou (ex.: outro nível de linguagem) → para a leitura antiga.
  useEffect(() => {
    parar();
  }, [titulo, subtitulo, blocos, parar]);

  // Esc volta para o profissional, de qualquer ponto da página.
  const voltarRef = useRef(onVoltar);
  useEffect(() => {
    voltarRef.current = onVoltar;
  }, [onVoltar]);
  useEffect(() => {
    function aoTeclar(e: globalThis.KeyboardEvent) {
      if (e.key !== "Escape" || e.defaultPrevented) return;
      e.preventDefault();
      parar();
      voltarRef.current();
    }
    document.addEventListener("keydown", aoTeclar);
    return () => document.removeEventListener("keydown", aoTeclar);
  }, [parar]);

  // Mantém o Tab dentro da folha: sem item focável depois (ou antes, com Shift) → dá a volta.
  function prenderFoco(e: KeyboardEvent<HTMLDivElement>) {
    if (e.key !== "Tab" || !folha.current) return;
    const itens = Array.from(folha.current.querySelectorAll<HTMLElement>(FOCAVEIS));
    const primeiro = itens[0];
    const ultimo = itens[itens.length - 1];
    const ativo = document.activeElement;
    if (!primeiro || !ultimo || !ativo) return;
    const segue = (el: HTMLElement) => Boolean(ativo.compareDocumentPosition(el) & Node.DOCUMENT_POSITION_FOLLOWING);
    if (e.shiftKey && !itens.some((el) => el !== ativo && !segue(el))) {
      e.preventDefault();
      ultimo.focus();
    } else if (!e.shiftKey && !itens.some((el) => el !== ativo && segue(el))) {
      e.preventDefault();
      primeiro.focus();
    }
  }

  function aoOuvir() {
    if (estado === "falando") return pausar();
    if (estado === "pausado") return retomar();
    if (conteudo.current) ler(coletarTextos(conteudo.current));
  }

  function voltar() {
    parar();
    onVoltar();
  }

  const rotuloOuvir = estado === "falando" ? "Pausar" : estado === "pausado" ? "Continuar" : "Ouvir";

  return (
    <div
      ref={folha}
      className={`patient ${styles.folha}`}
      role="dialog"
      aria-modal="true"
      aria-labelledby={idTitulo}
      onKeyDown={prenderFoco}
    >
      <div className={styles.topo}>
        <div className={styles.topoInterno}>
          <button type="button" className={styles.botao} onClick={voltar}>
            <svg {...ICONE} aria-hidden="true" focusable="false">
              <path d="M15 5l-7 7 7 7" />
            </svg>
            Voltar para o profissional
          </button>
          {suportaVoz ? (
            <button type="button" className={styles.botao} onClick={aoOuvir} disabled={ocupado}>
              <svg {...ICONE} aria-hidden="true" focusable="false">
                {estado === "falando" ? (
                  <path d="M8 5v14M16 5v14" />
                ) : (
                  <>
                    <path d="M4 9.5v5h4l5 4.5v-14L8 9.5z" />
                    <path d="M16.5 8.5a5 5 0 0 1 0 7M19 6a8.5 8.5 0 0 1 0 12" />
                  </>
                )}
              </svg>
              {rotuloOuvir}
            </button>
          ) : null}
        </div>
      </div>

      <div className={styles.corpo}>
        {suportaVoz === false ? (
          <p className={styles.aviso}>
            Este navegador não lê o texto em voz alta. Peça ao profissional para ler com você.
          </p>
        ) : null}
        {controles ? <div className={styles.controles}>{controles}</div> : null}

        <div ref={conteudo} className={styles.conteudo} aria-busy={ocupado}>
          <h1 id={idTitulo} ref={tituloRef} tabIndex={-1} className={styles.titulo} data-ouvir="">
            {titulo}
          </h1>
          {subtitulo ? (
            <p className={styles.subtitulo} data-ouvir="">
              {subtitulo}
            </p>
          ) : null}
          {blocos.length > 0 ? <ListaBlocos blocos={blocos} /> : null}
          {children ? <div className={styles.extra}>{children}</div> : null}
        </div>
      </div>

      <footer className={styles.rodape}>
        <div className={styles.rodapeInterno}>
          {paginasFonte.length > 0 ? (
            <p>Fonte: Manual do Ministério da Saúde, p. {formatarPaginas(paginasFonte)}</p>
          ) : null}
          <p>VacinAI — projeto de hackathon</p>
        </div>
      </footer>
    </div>
  );
}

const ICONE = {
  viewBox: "0 0 24 24",
  width: 26,
  height: 26,
  fill: "none",
  stroke: "currentColor",
  strokeWidth: 2.5,
  strokeLinecap: "round" as const,
  strokeLinejoin: "round" as const,
};

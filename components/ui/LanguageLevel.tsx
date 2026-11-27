"use client";
/**
 * Seletor de nível de linguagem (design system §3.6).
 * Padrão de radiogroup do WAI-ARIA: Tab entra no item marcado; setas, Home e End mudam a escolha.
 * Ao mudar, anuncia "Texto em linguagem …" numa região live e não mexe na rolagem.
 */
import { useId, useRef, useState, type KeyboardEvent } from "react";
import { NIVEIS_LINGUAGEM, ROTULO_NIVEL, type NivelLinguagem } from "@/lib/types";
import styles from "./LanguageLevel.module.css";

interface LanguageLevelProps {
  valor: NivelLinguagem;
  onChange: (nivel: NivelLinguagem) => void;
  rotulo?: string;
}

export function anuncioNivel(nivel: NivelLinguagem): string {
  return `Texto em linguagem ${ROTULO_NIVEL[nivel].toLowerCase()}`;
}

export function LanguageLevel({ valor, onChange, rotulo = "Nível de linguagem" }: LanguageLevelProps) {
  const idRotulo = useId();
  const botoes = useRef<Array<HTMLButtonElement | null>>([]);
  const [anuncio, setAnuncio] = useState("");

  function escolher(nivel: NivelLinguagem, focar: boolean) {
    if (focar) botoes.current[NIVEIS_LINGUAGEM.indexOf(nivel)]?.focus({ preventScroll: true });
    if (nivel === valor) return;
    setAnuncio(anuncioNivel(nivel));
    onChange(nivel);
  }

  function aoTeclar(e: KeyboardEvent<HTMLButtonElement>, indice: number) {
    const total = NIVEIS_LINGUAGEM.length;
    let alvo: number | null = null;
    if (e.key === "ArrowRight" || e.key === "ArrowDown") alvo = (indice + 1) % total;
    else if (e.key === "ArrowLeft" || e.key === "ArrowUp") alvo = (indice - 1 + total) % total;
    else if (e.key === "Home") alvo = 0;
    else if (e.key === "End") alvo = total - 1;
    if (alvo === null) return;
    e.preventDefault(); // evita rolar a página com as setas
    const nivel = NIVEIS_LINGUAGEM[alvo];
    if (nivel) escolher(nivel, true);
  }

  return (
    <div className={styles.grupo}>
      <span id={idRotulo} className={styles.rotulo}>
        {rotulo}
      </span>
      <div role="radiogroup" aria-labelledby={idRotulo} className={styles.opcoes}>
        {NIVEIS_LINGUAGEM.map((nivel, i) => {
          const marcado = nivel === valor;
          return (
            <button
              key={nivel}
              ref={(el) => {
                botoes.current[i] = el;
              }}
              type="button"
              role="radio"
              aria-checked={marcado}
              tabIndex={marcado ? 0 : -1}
              className={styles.opcao}
              onClick={() => escolher(nivel, false)}
              onKeyDown={(e) => aoTeclar(e, i)}
            >
              <svg
                className={styles.marca}
                viewBox="0 0 24 24"
                width="22"
                height="22"
                aria-hidden="true"
                focusable="false"
                fill="none"
                stroke="currentColor"
                strokeWidth="2.5"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                {marcado ? <path d="M5 12.5l4.5 4.5L19 7.5" /> : <circle cx="12" cy="12" r="7" />}
              </svg>
              {ROTULO_NIVEL[nivel]}
            </button>
          );
        })}
      </div>
      <p className="visually-hidden" aria-live="polite" aria-atomic="true">
        {anuncio}
      </p>
    </div>
  );
}

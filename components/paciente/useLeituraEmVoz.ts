"use client";
/**
 * Leitura em voz alta com a Web Speech API (pt-BR).
 * Fala trecho a trecho (um por elemento marcado com data-ouvir) para que pausar e retomar
 * funcionem e para evitar o corte de falas longas em alguns navegadores.
 */
import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from "react";

export type EstadoLeitura = "parado" | "falando" | "pausado";

const assinarNada = () => () => {};

/** null = ainda não sabemos (render no servidor); true/false depois de hidratar. */
export function useSuportaVoz(): boolean | null {
  return useSyncExternalStore(
    assinarNada,
    () => typeof window !== "undefined" && "speechSynthesis" in window && "SpeechSynthesisUtterance" in window,
    () => null,
  );
}

function vozPtBr(): SpeechSynthesisVoice | undefined {
  const vozes = window.speechSynthesis.getVoices();
  return (
    vozes.find((v) => v.lang === "pt-BR") ??
    vozes.find((v) => v.lang.replace("_", "-").toLowerCase() === "pt-br") ??
    vozes.find((v) => v.lang.toLowerCase().startsWith("pt"))
  );
}

/** Textos para ler, na ordem do DOM (que é a ordem da tela). */
export function coletarTextos(raiz: HTMLElement): string[] {
  return Array.from(raiz.querySelectorAll<HTMLElement>("[data-ouvir]"))
    .map((el) => el.textContent?.replace(/\s+/g, " ").trim() ?? "")
    .filter(Boolean);
}

export function useLeituraEmVoz() {
  const [estado, setEstado] = useState<EstadoLeitura>("parado");
  /** Cada leitura nova invalida os callbacks da anterior. */
  const geracao = useRef(0);

  const parar = useCallback(() => {
    geracao.current += 1;
    if (typeof window !== "undefined" && "speechSynthesis" in window) window.speechSynthesis.cancel();
    setEstado("parado");
  }, []);

  const ler = useCallback((textos: string[]) => {
    if (!("speechSynthesis" in window) || textos.length === 0) return;
    const synth = window.speechSynthesis;
    synth.cancel();
    const minha = ++geracao.current;
    const voz = vozPtBr();
    textos.forEach((texto, i) => {
      const fala = new SpeechSynthesisUtterance(texto);
      fala.lang = "pt-BR";
      if (voz) fala.voice = voz;
      fala.rate = 0.95;
      if (i === textos.length - 1) {
        fala.onend = () => {
          if (geracao.current === minha) setEstado("parado");
        };
      }
      fala.onerror = (ev) => {
        if (geracao.current !== minha) return;
        if (ev.error === "interrupted" || ev.error === "canceled") return;
        geracao.current += 1;
        synth.cancel();
        setEstado("parado");
      };
      synth.speak(fala);
    });
    setEstado("falando");
  }, []);

  const pausar = useCallback(() => {
    window.speechSynthesis.pause();
    setEstado("pausado");
  }, []);

  const retomar = useCallback(() => {
    window.speechSynthesis.resume();
    setEstado("falando");
  }, []);

  // Ao sair da tela, nada continua falando.
  useEffect(() => parar, [parar]);

  return { estado, ler, pausar, retomar, parar };
}

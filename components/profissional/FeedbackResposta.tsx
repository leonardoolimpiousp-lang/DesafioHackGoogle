"use client";

/**
 * Botões "Útil" / "Não útil" (P1-2). Envia só o hash SHA-256 da pergunta, nunca o texto.
 * O motivo é uma escolha fechada (sem texto livre, para não coletar dados do paciente).
 */
import { useEffect, useId, useRef, useState } from "react";
import type { FeedbackRequest } from "@/lib/contracts";
import { hashPergunta } from "./resposta";
import { IconeVisto } from "./Icones";
import styles from "./FeedbackResposta.module.css";

const MOTIVOS = [
  "Resposta errada",
  "Faltou informação",
  "A citação não confere com o manual",
  "Difícil de entender",
] as const;

type Fase = "inicio" | "motivo" | "enviando" | "enviado" | "erro";

export default function FeedbackResposta({ pergunta }: { pergunta: string }) {
  const id = useId();
  const [fase, setFase] = useState<Fase>("inicio");
  const [ultimo, setUltimo] = useState<FeedbackRequest | null>(null);
  const foco = useRef<HTMLElement | null>(null);
  const primeiraMudanca = useRef(true);

  // O botão clicado some da tela; leva o foco ao novo conteúdo para não perdê-lo.
  useEffect(() => {
    if (primeiraMudanca.current) {
      primeiraMudanca.current = false;
      return;
    }
    foco.current?.focus();
  }, [fase]);

  const anuncio =
    fase === "enviando"
      ? "Registrando retorno…"
      : fase === "enviado"
        ? "Retorno registrado."
        : fase === "erro"
          ? "Não foi possível registrar o retorno."
          : "";

  async function enviar(util: boolean, motivo?: string) {
    setFase("enviando");
    try {
      const corpo: FeedbackRequest = { util, perguntaHash: await hashPergunta(pergunta) };
      if (motivo) corpo.motivo = motivo;
      setUltimo(corpo);
      const res = await fetch("/api/feedback", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify(corpo),
      });
      setFase(res.ok ? "enviado" : "erro");
    } catch {
      setFase("erro");
    }
  }

  return (
    <div className={styles.feedback}>
      <p className="visually-hidden" role="status">
        {anuncio}
      </p>
      {fase === "inicio" && (
        <div className={styles.linha}>
          <p className={styles.pergunta} id={`${id}-p`} ref={(el) => void (foco.current = el)} tabIndex={-1}>
            Esta resposta ajudou?
          </p>
          <div className={styles.botoes} role="group" aria-labelledby={`${id}-p`}>
            <button type="button" className="btn btn-secondary" onClick={() => enviar(true)}>
              Útil
            </button>
            <button type="button" className="btn btn-secondary" onClick={() => setFase("motivo")}>
              Não útil
            </button>
          </div>
        </div>
      )}

      {fase === "motivo" && (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            const motivo = new FormData(e.currentTarget).get("motivo");
            void enviar(false, typeof motivo === "string" && motivo ? motivo : undefined);
          }}
        >
          <fieldset className={styles.motivos}>
            <legend className={styles.pergunta}>
              <span ref={(el) => void (foco.current = el)} tabIndex={-1}>
                O que faltou? (opcional)
              </span>
            </legend>
            {MOTIVOS.map((m) => (
              <label key={m} className={styles.opcao}>
                <input type="radio" name="motivo" value={m} />
                {m}
              </label>
            ))}
          </fieldset>
          <div className={styles.botoes}>
            <button type="submit" className="btn btn-primary">
              Registrar retorno
            </button>
            <button type="button" className="btn btn-secondary" onClick={() => setFase("inicio")}>
              Cancelar
            </button>
          </div>
        </form>
      )}

      {fase === "enviando" && (
        <p className={styles.pergunta} ref={(el) => void (foco.current = el)} tabIndex={-1}>
          Registrando retorno…
        </p>
      )}

      {fase === "enviado" && (
        <p className={styles.ok} ref={(el) => void (foco.current = el)} tabIndex={-1}>
          <IconeVisto />
          Obrigado. Seu retorno foi registrado (sem o texto da pergunta).
        </p>
      )}

      {fase === "erro" && (
        <div className={styles.linha}>
          <p className={styles.pergunta} ref={(el) => void (foco.current = el)} tabIndex={-1}>
            Não foi possível registrar o retorno.
          </p>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => (ultimo ? enviar(ultimo.util, ultimo.motivo) : setFase("inicio"))}
          >
            Tentar de novo
          </button>
        </div>
      )}
    </div>
  );
}

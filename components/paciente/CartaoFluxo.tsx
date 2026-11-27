"use client";
/**
 * Cartão pós-vacina (P0-5), em dois passos:
 * 1. O profissional preenche (opcional) a próxima dose, com a data já aprazada no cartão de vacinação.
 * 2. "Mostrar ao paciente" abre a folha do paciente com o cartão e o botão "Ouvir".
 */
import { useId, useRef, useState, type FormEvent } from "react";
import { AlarmCard } from "@/components/ui/AlarmCard";
import { PatientView } from "@/components/ui/PatientView";
import { lerProximaDose } from "@/lib/paciente/cartao";
import { ORIENTACOES_ESPERA, paraBlocos } from "@/lib/paciente/orientacoes";
import type { CartaoPosVacina } from "@/lib/types";
import styles from "./CartaoFluxo.module.css";

const ROTULOS_DOSE = ["D2", "D3", "Reforço"] as const;
const ESPERA = paraBlocos(ORIENTACOES_ESPERA);

interface CartaoFluxoProps {
  cartao: CartaoPosVacina;
  nomeVacina: string;
}

export function CartaoFluxo({ cartao, nomeVacina }: CartaoFluxoProps) {
  const id = useId();
  const [rotulo, setRotulo] = useState("");
  const [data, setData] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [mostrando, setMostrando] = useState<CartaoPosVacina | null>(null);
  const botaoMostrar = useRef<HTMLButtonElement>(null);

  function aoEnviar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (data && !rotulo) {
      setErro("Escolha qual é a próxima dose ou apague a data.");
      return;
    }
    try {
      setErro(null);
      setMostrando({ ...cartao, proximaDose: lerProximaDose(rotulo, data) });
    } catch {
      setErro("A data da próxima dose não é válida. Confira dia, mês e ano.");
    }
  }

  function voltar() {
    setMostrando(null);
    // Ao fechar a folha, o foco volta ao botão que a abriu (design system §3.7).
    requestAnimationFrame(() => botaoMostrar.current?.focus());
  }

  if (mostrando) {
    return (
      <PatientView
        titulo="Depois da vacina"
        subtitulo={nomeVacina}
        blocos={ESPERA}
        paginasFonte={mostrando.paginasFonte}
        onVoltar={voltar}
      >
        <AlarmCard cartao={mostrando} nomeVacina={nomeVacina} />
      </PatientView>
    );
  }

  const idDica = `${id}-dica`;
  const idErro = `${id}-erro`;

  return (
    <section aria-labelledby={`${id}-titulo`} className={styles.pagina}>
      <h1 id={`${id}-titulo`}>Cartão pós-vacina</h1>
      <p className={styles.vacina}>{nomeVacina}</p>
      <p>
        O cartão mostra ao paciente o que é normal, os sinais de alarme e a próxima dose. Os textos vêm do manual;
        a próxima dose, só de você.
      </p>

      <form onSubmit={aoEnviar} noValidate className={styles.form}>
        <fieldset className={styles.fieldset}>
          <legend className={styles.legenda}>Próxima dose (opcional)</legend>
          <p id={idDica} className={styles.dica}>
            Use a data aprazada no cartão de vacinação. O VacinAI não calcula datas.
          </p>

          <div className={styles.campo}>
            <label htmlFor={`${id}-rotulo`}>Dose</label>
            <select
              id={`${id}-rotulo`}
              value={rotulo}
              onChange={(e) => setRotulo(e.target.value)}
              aria-describedby={idDica}
            >
              <option value="">Sem próxima dose</option>
              {ROTULOS_DOSE.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </select>
          </div>

          <div className={styles.campo}>
            <label htmlFor={`${id}-data`}>Data da próxima dose</label>
            <input
              id={`${id}-data`}
              type="date"
              value={data}
              onChange={(e) => setData(e.target.value)}
              aria-describedby={erro ? `${idDica} ${idErro}` : idDica}
              aria-invalid={erro ? true : undefined}
            />
          </div>
        </fieldset>

        <div aria-live="polite">
          {erro ? (
            <p id={idErro} className={styles.erro}>
              <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true" focusable="false" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
                <path d="M12 3l10 18H2z" />
                <path d="M12 10v5" />
                <path d="M12 18v.01" />
              </svg>
              <span>{erro}</span>
            </p>
          ) : null}
        </div>

        <button ref={botaoMostrar} type="submit" className="btn btn-primary">
          Mostrar ao paciente
        </button>
      </form>
    </section>
  );
}

/**
 * Campo de pergunta livre. Formulário GET simples para /perguntar (funciona sem JS).
 * `vacina` (slug) vai junto quando a pergunta parte de uma ficha.
 */
import { useId } from "react";
import styles from "./PerguntaForm.module.css";

interface Props {
  rotulo?: string;
  valorInicial?: string;
  vacina?: { slug: string; nome: string };
}

export const LIMITE_PERGUNTA = 500;

export default function PerguntaForm({ rotulo = "Pergunta ao manual", valorInicial = "", vacina }: Props) {
  const id = useId();
  return (
    <form action="/perguntar" method="get" className={styles.form}>
      <label htmlFor={`${id}-q`} className={styles.rotulo}>
        {rotulo}
      </label>
      <p id={`${id}-dica`} className={styles.dica}>
        {vacina ? `A pergunta será feita sobre: ${vacina.nome}. ` : ""}A resposta cita seção e página do manual. Não
        escreva nome ou dados do paciente.
      </p>
      <textarea
        id={`${id}-q`}
        name="q"
        className={styles.campo}
        rows={3}
        required
        maxLength={LIMITE_PERGUNTA}
        defaultValue={valorInicial}
        aria-describedby={`${id}-dica`}
      />
      {vacina && <input type="hidden" name="vacina" value={vacina.slug} />}
      <button type="submit" className={`btn btn-primary ${styles.botao}`}>
        Perguntar ao manual
      </button>
    </form>
  );
}

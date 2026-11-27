/**
 * Blocos do Modo Paciente: pictograma (64 px) + frase. Uma ideia por bloco.
 * O pictograma é decorativo: a frase ao lado já diz o mesmo.
 * `data-ouvir` marca o que o botão "Ouvir" lê, na ordem da tela.
 */
import type { BlocoPaciente } from "@/lib/types";
import { Pictograma } from "./Pictograma";
import styles from "./ListaBlocos.module.css";

export function ListaBlocos({ blocos }: { blocos: readonly BlocoPaciente[] }) {
  return (
    <ul className={styles.lista}>
      {blocos.map((b, i) => (
        <li key={i} className={styles.bloco}>
          <span className={styles.pictograma}>
            {b.pictograma ? <Pictograma id={b.pictograma} decorativo /> : null}
          </span>
          <p className={styles.texto} data-ouvir="">
            {b.texto}
          </p>
        </li>
      ))}
    </ul>
  );
}

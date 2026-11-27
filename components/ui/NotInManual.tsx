/**
 * Aviso "não consta no manual" (design system §3.5).
 * Nunca mostra número de dose, idade ou intervalo: só diz que o manual não traz e onde procurar.
 */
import { IconeLivroDuvida } from "@/components/profissional/Icones";
import styles from "./NotInManual.module.css";

export default function NotInManual({ nivelTitulo = "h2" }: { nivelTitulo?: "h2" | "h3" }) {
  const Titulo = nivelTitulo;
  return (
    <div className={styles.aviso}>
      <IconeLivroDuvida className={styles.icone} width={32} height={32} />
      <div>
        <Titulo className={styles.titulo}>O manual não traz essa informação</Titulo>
        <p>
          Nenhum trecho do Manual de Normas e Procedimentos para Vacinação responde a esta pergunta. Para não
          arriscar uma informação inventada, o VacinAI não responde.
        </p>
        <p className={styles.ondeTitulo}>Onde procurar:</p>
        <ul className={styles.lista}>
          <li>Calendário Nacional de Vacinação vigente</li>
          <li>Notas técnicas do Programa Nacional de Imunizações (PNI)</li>
          <li>Coordenação de imunização do seu município ou estado</li>
        </ul>
      </div>
    </div>
  );
}

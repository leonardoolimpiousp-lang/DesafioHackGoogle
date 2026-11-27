/** Tela inicial do Modo Profissional: busca de vacina + pergunta livre. */
import type { ItemBusca } from "@/lib/busca";
import VaccineSearch from "@/components/ui/VaccineSearch";
import PerguntaForm from "./PerguntaForm";
import styles from "./Inicio.module.css";

export default function Inicio({ itens }: { itens: ItemBusca[] }) {
  return (
    <div className={styles.home}>
      <h1 className={styles.titulo}>Consulta ao manual de vacinação</h1>
      <p className={styles.intro}>
        Fichas das vacinas e respostas com seção e página do Manual de Normas e Procedimentos para Vacinação.
      </p>
      <VaccineSearch
        itens={itens}
        complemento={
          <div className={styles.pergunta}>
            <PerguntaForm rotulo="Ou faça uma pergunta ao manual" />
          </div>
        }
      />
    </div>
  );
}

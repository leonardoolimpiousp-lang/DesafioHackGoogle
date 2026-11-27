/**
 * Cartão de sinais de alarme (design system §3.8, P0-5). Três blocos fixos:
 * 1. "Pode acontecer e é normal" — só o que o manual detalha; senão, encaminha ao profissional.
 * 2. "Procure a UBS ou um serviço de saúde se…" — fundo --red-tint, ícone de alerta, borda --red.
 * 3. "Sua próxima dose" — selo de dose + data vinda do profissional (nunca da IA).
 */
import { ListaBlocos } from "@/components/paciente/ListaBlocos";
import { Pictograma } from "@/components/paciente/Pictograma";
import { formatarDataBR } from "@/lib/paciente/formatar";
import { ORIENTACOES_RETORNO, paraBlocos } from "@/lib/paciente/orientacoes";
import type { CartaoPosVacina } from "@/lib/types";
import { DoseStamp } from "./DoseStamp";
import styles from "./AlarmCard.module.css";

interface AlarmCardProps {
  cartao: CartaoPosVacina;
  /** Nome da vacina para o selo de dose */
  nomeVacina: string;
}

const RETORNO = paraBlocos(ORIENTACOES_RETORNO);

export function AlarmCard({ cartao, nomeVacina }: AlarmCardProps) {
  const { normal, alarme, proximaDose } = cartao;
  return (
    <div className={styles.cartao}>
      <section className={`${styles.bloco} ${styles.normal}`} aria-labelledby="cartao-normal">
        <h2 id="cartao-normal" className={styles.titulo} data-ouvir="">
          Pode acontecer e é normal
        </h2>
        {normal ? (
          <ListaBlocos blocos={normal} />
        ) : (
          <p className={styles.frase} data-ouvir="">
            Pergunte ao profissional que aplicou a vacina.
          </p>
        )}
      </section>

      <section className={`${styles.bloco} ${styles.alarme}`} aria-labelledby="cartao-alarme">
        <h2 id="cartao-alarme" className={styles.titulo}>
          <Pictograma id="alarme" decorativo tamanho={40} className={styles.iconeAlarme} />
          <span data-ouvir="">Procure a UBS ou um serviço de saúde se…</span>
        </h2>
        <ListaBlocos blocos={alarme} />
      </section>

      <section className={`${styles.bloco} ${styles.dose}`} aria-labelledby="cartao-dose">
        <h2 id="cartao-dose" className={styles.titulo} data-ouvir="">
          Sua próxima dose
        </h2>
        {proximaDose ? (
          <>
            <DoseStamp
              vacina={nomeVacina}
              rotulo={proximaDose.rotulo}
              estado="pendente"
              data={proximaDose.data}
              className={styles.selo}
            />
            <p className={styles.frase} data-ouvir="">
              {proximaDose.data
                ? `Volte à unidade de saúde em ${formatarDataBR(proximaDose.data)}.`
                : "Pergunte ao profissional a data em que você deve voltar."}
            </p>
          </>
        ) : (
          <p className={styles.frase} data-ouvir="">
            Pergunte ao profissional se há outra dose desta vacina.
          </p>
        )}
        <ListaBlocos blocos={RETORNO} />
      </section>
    </div>
  );
}

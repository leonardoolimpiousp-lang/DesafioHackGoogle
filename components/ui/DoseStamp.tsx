/**
 * Selo de dose — marca do produto (design system §3.9).
 * Quadrado de 56 px com borda dupla, como o campo carimbado da caderneta.
 * Estado sempre com ícone + texto; nome acessível completo num texto oculto.
 * Reutilizável pela carteira simulada (F5).
 */
import { formatarDataBR } from "@/lib/paciente/formatar";
import styles from "./DoseStamp.module.css";

export type EstadoDose = "aplicada" | "pendente" | "atrasada" | "nao-indicada";

export interface DoseStampProps {
  /** Nome da vacina, para o nome acessível ("Tríplice viral, dose 1, aplicada em 12/02/2026") */
  vacina: string;
  /** "D1", "D2", "D3", "Reforço"… */
  rotulo: string;
  estado: EstadoDose;
  /** ISO AAAA-MM-DD. Aplicada: data da aplicação; pendente: a partir de; atrasada: desde. */
  data?: string;
  /** Só para dose aplicada */
  lote?: string;
  className?: string;
}

/** "D1" → "dose 1"; "Reforço" → "reforço"; outros ficam como vieram. */
export function rotuloPorExtenso(rotulo: string): string {
  const m = /^D(\d+)$/i.exec(rotulo.trim());
  if (m) return `dose ${m[1]}`;
  return rotulo.trim().toLowerCase();
}

/** Texto dentro do carimbo de 56 px: "Reforço" vira "Ref." (o nome acessível segue completo). */
export function rotuloNoCarimbo(rotulo: string): string {
  const r = rotulo.trim();
  return r.length <= 3 ? r : `${r.slice(0, 3)}.`;
}

function textoEstado(estado: EstadoDose, data?: string): string {
  const d = data ? formatarDataBR(data) : null;
  switch (estado) {
    case "aplicada":
      return d ? `aplicada em ${d}` : "aplicada";
    case "pendente":
      return d ? `a partir de ${d}` : "pendente";
    case "atrasada":
      return d ? `atrasada desde ${d}` : "atrasada";
    case "nao-indicada":
      return "não se aplica nesta idade";
  }
}

export function nomeAcessivelDose({ vacina, rotulo, estado, data, lote }: DoseStampProps): string {
  const partes = [vacina, rotuloPorExtenso(rotulo)];
  partes.push(estado === "pendente" && data ? `pendente, ${textoEstado(estado, data)}` : textoEstado(estado, data));
  if (estado === "aplicada" && lote) partes.push(`lote ${lote}`);
  return partes.join(", ");
}

function IconeEstado({ estado }: { estado: EstadoDose }) {
  const comum = {
    viewBox: "0 0 24 24",
    width: 24,
    height: 24,
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 2.5,
    strokeLinecap: "round" as const,
    strokeLinejoin: "round" as const,
    "aria-hidden": true,
    focusable: "false" as const,
  };
  switch (estado) {
    case "aplicada":
      return (
        <svg {...comum}>
          <path d="M5 12.5l4.5 4.5L19 7.5" />
        </svg>
      );
    case "pendente":
      return (
        <svg {...comum}>
          <rect x="4" y="5" width="16" height="15" rx="2" />
          <path d="M4 10h16M9 3v4M15 3v4" />
        </svg>
      );
    case "atrasada":
      return (
        <svg {...comum}>
          <circle cx="12" cy="12" r="8.5" />
          <path d="M12 7.5V12l3 2" />
        </svg>
      );
    case "nao-indicada":
      return (
        <svg {...comum}>
          <path d="M6 12h12" />
        </svg>
      );
  }
}

export function DoseStamp(props: DoseStampProps) {
  const { rotulo, estado, data, lote, className } = props;
  const estadoTexto = textoEstado(estado, data);
  return (
    <p className={[styles.selo, styles[estado], className].filter(Boolean).join(" ")}>
      <span className="visually-hidden" data-ouvir="">
        {nomeAcessivelDose(props)}
      </span>
      <span className={styles.carimbo} aria-hidden="true">
        {rotuloNoCarimbo(rotulo)}
      </span>
      <span className={styles.detalhe} aria-hidden="true">
        <span className={styles.estado}>
          <span className={styles.icone}>
            <IconeEstado estado={estado} />
          </span>
          <span className={estado === "nao-indicada" ? undefined : "mono"}>{estadoTexto}</span>
        </span>
        {estado === "aplicada" && lote ? <span className={`${styles.lote} mono`}>Lote {lote}</span> : null}
      </span>
    </p>
  );
}

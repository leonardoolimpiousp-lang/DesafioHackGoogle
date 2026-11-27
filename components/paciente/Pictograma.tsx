/**
 * Biblioteca fechada de pictogramas do Modo Paciente (design system §4).
 * SVG inline desenhado à mão: viewBox 64, traço 2,5, cantos arredondados, currentColor.
 */
import type { ReactNode } from "react";
import type { PictogramaId } from "@/lib/types";

export const ALT_PICTOGRAMA: Record<PictogramaId, string> = {
  "local-braco": "Vacina no braço",
  "local-coxa": "Vacina na coxa",
  "gota-oral": "Vacina em gotas, pela boca",
  febre: "Febre",
  "dor-local": "Dor no local da vacina",
  inchaco: "Vermelhidão ou inchaço no local",
  alarme: "Sinal de alarme",
  "falta-ar": "Falta de ar",
  desmaio: "Tontura ou desmaio",
  retorno: "Volte à unidade de saúde",
  calendario: "Data da próxima dose",
  gestante: "Gestante",
  alergia: "Alergia",
  aguardar: "Espere 15 minutos na unidade",
};

/** Busto de pessoa, base de "local-braco" e "dor-local". */
const BUSTO = (
  <>
    <circle cx="24" cy="15" r="8" />
    <path d="M8 58V45c0-9.4 7.2-16 16-16s16 6.6 16 16v13" />
    <path d="M40 45v13" />
  </>
);

const DESENHOS: Record<PictogramaId, ReactNode> = {
  "local-braco": (
    <>
      {BUSTO}
      <circle cx="36" cy="37" r="3.5" fill="currentColor" stroke="none" />
      <path d="M44 30l8-5M46 37h9M44 44l8 5" />
    </>
  ),
  "local-coxa": (
    <>
      {/* perna de bebê em pé: coxa gordinha, joelho, canela e pé; ponto no meio da coxa */}
      <path d="M18 6c-2 8-2 18 1 26 2 5 3 9 3 14v8h20a3 3 0 0 0 0-6H33v-4c0-5 2-9 4-14 3-8 3-16 1-24" />
      <path d="M20 30h5M36 30h-4" />
      <circle cx="28" cy="17" r="3.5" fill="currentColor" stroke="none" />
    </>
  ),
  "gota-oral": (
    <>
      <path d="M32 6s-8 9.5-8 15a8 8 0 0 0 16 0c0-5.5-8-15-8-15z" />
      <path d="M12 44c6-6 34-6 40 0-6 9-34 9-40 0z" />
      <path d="M12 44c10 3 30 3 40 0" />
    </>
  ),
  febre: (
    <>
      <path d="M26 39V12a6 6 0 0 1 12 0v27a11 11 0 1 1-12 0z" />
      <path d="M32 46V22" strokeWidth="5" />
      <circle cx="32" cy="48" r="5" fill="currentColor" stroke="none" />
      <path d="M44 14h6M44 22h6M44 30h6" />
    </>
  ),
  "dor-local": (
    <>
      {BUSTO}
      <circle cx="36" cy="37" r="3.5" />
      <path d="M44 27l4 3-4 3 4 3M47 40l4 3-4 3 4 3" />
    </>
  ),
  inchaco: (
    <>
      <path d="M4 46c12 0 14-14 28-14s16 14 28 14" />
      <circle cx="32" cy="38" r="16" strokeDasharray="4 5" />
      <path d="M4 54h56" />
    </>
  ),
  alarme: (
    <>
      <path d="M32 8L58 54H6z" />
      <path d="M32 24v15" strokeWidth="4" />
      <circle cx="32" cy="47" r="2.6" fill="currentColor" stroke="none" />
    </>
  ),
  "falta-ar": (
    <>
      <path d="M32 6v22l-6 6M32 28l6 6" />
      <path d="M26 20c-8 0-16 10-16 24 0 8 4 12 10 10 5-1 7-6 7-12V20" />
      <path d="M38 20c8 0 16 10 16 24 0 8-4 12-10 10-5-1-7-6-7-12V20" />
    </>
  ),
  desmaio: (
    <>
      <circle cx="13" cy="40" r="6" />
      <rect x="22" y="36" width="34" height="10" rx="5" />
      <path d="M4 54h56" />
      <path d="M8 26c2-4 8-4 10 0M18 20c2-4 8-4 10 0" />
    </>
  ),
  retorno: (
    <>
      <path d="M24 30l17-14 17 14v24H24z" />
      <path d="M41 32v12M35 38h12" />
      <path d="M4 44h14M12 37l7 7-7 7" />
    </>
  ),
  calendario: (
    <>
      <rect x="9" y="14" width="46" height="42" rx="4" />
      <path d="M9 26h46M21 8v12M43 8v12" />
      <path d="M18 36h4M30 36h4M18 46h4" />
      <rect x="38" y="40" width="10" height="10" rx="2" fill="currentColor" stroke="none" />
    </>
  ),
  gestante: (
    <>
      <circle cx="30" cy="11" r="6" />
      <path d="M26 21c-4 7-4 14-2 19 2 6 3 12 1 18" />
      <path d="M34 21c2 5 2 8 4 10 10 4 10 16 0 18-2 3-2 6-2 9" />
      <path d="M27 28l7 6" />
    </>
  ),
  alergia: (
    <>
      <path d="M20 34V16a3 3 0 0 1 6 0v14M26 28V11a3 3 0 0 1 6 0v17M32 28V13a3 3 0 0 1 6 0v17M38 30V19a3 3 0 0 1 6 0v19c0 11-7 18-15 18h-2c-6 0-10-3-13-8l-6-10a3 3 0 0 1 5-3l5 6" />
      <circle cx="27" cy="42" r="1.8" fill="currentColor" stroke="none" />
      <circle cx="35" cy="38" r="1.8" fill="currentColor" stroke="none" />
      <circle cx="33" cy="47" r="1.8" fill="currentColor" stroke="none" />
    </>
  ),
  aguardar: (
    <>
      <circle cx="32" cy="36" r="22" />
      <path d="M32 36V18a18 18 0 0 1 18 18z" fill="currentColor" fillOpacity="0.2" stroke="none" />
      <path d="M32 36V20M32 36h12" />
      <path d="M27 8h10M32 8v6" />
    </>
  ),
};

interface PictogramaProps {
  id: PictogramaId;
  /** true quando a frase ao lado já diz o mesmo (alt vazio, árvore de decisão do W3C). */
  decorativo?: boolean;
  /** Lado em px. Padrão: 64 (design system §3.7). */
  tamanho?: number;
  className?: string;
}

export function Pictograma({ id, decorativo = false, tamanho = 64, className }: PictogramaProps) {
  const acessibilidade = decorativo
    ? ({ "aria-hidden": true } as const)
    : ({ role: "img", "aria-label": ALT_PICTOGRAMA[id] } as const);
  return (
    <svg
      viewBox="0 0 64 64"
      width={tamanho}
      height={tamanho}
      fill="none"
      stroke="currentColor"
      strokeWidth={2.5}
      strokeLinecap="round"
      strokeLinejoin="round"
      focusable="false"
      className={className}
      {...acessibilidade}
    >
      {DESENHOS[id]}
    </svg>
  );
}

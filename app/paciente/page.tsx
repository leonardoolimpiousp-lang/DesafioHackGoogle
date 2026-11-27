import type { Metadata } from "next";
import { Suspense } from "react";
import { ModoPaciente } from "@/components/paciente/ModoPaciente";

export const metadata: Metadata = { title: "Mostrar ao paciente" };

// useSearchParams exige um limite de Suspense para não bloquear o pré-render.
export default function PaginaPaciente() {
  return (
    <Suspense fallback={<p role="status">Preparando a explicação…</p>}>
      <ModoPaciente />
    </Suspense>
  );
}

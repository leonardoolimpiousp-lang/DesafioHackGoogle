import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { listarFichas, obterFicha } from "@/lib/fichas";
import VaccineSheet from "@/components/ui/VaccineSheet";

type Props = { params: Promise<{ slug: string }> };

// Fichas são estáticas (geradas no build); slug fora da lista vira 404.
export const dynamicParams = false;

export function generateStaticParams() {
  return listarFichas().map((f) => ({ slug: f.slug }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const ficha = obterFicha((await params).slug);
  if (!ficha) return { title: "Vacina não encontrada" };
  return {
    title: ficha.sigla ? `${ficha.nome} (${ficha.sigla})` : ficha.nome,
    description: `Ficha da vacina com seção e página do manual: § ${ficha.secao}, p. ${ficha.paginaIni}–${ficha.paginaFim}.`,
  };
}

export default async function PaginaVacina({ params }: Props) {
  const ficha = obterFicha((await params).slug);
  if (!ficha) notFound();
  return <VaccineSheet ficha={ficha} />;
}

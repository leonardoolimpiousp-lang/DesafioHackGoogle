import type { Metadata } from "next";
import Link from "next/link";
import { CartaoFluxo } from "@/components/paciente/CartaoFluxo";
import { montarCartao } from "@/lib/paciente/cartao";
import { obterFicha } from "@/lib/fichas";

export const metadata: Metadata = { title: "Cartão pós-vacina" };

interface PaginaCartaoProps {
  searchParams: Promise<Record<string, string | string[] | undefined>>;
}

export default async function PaginaCartao({ searchParams }: PaginaCartaoProps) {
  const { ficha: param } = await searchParams;
  const slug = Array.isArray(param) ? param[0] : param;
  const ficha = slug ? obterFicha(slug) : undefined;

  if (!ficha) {
    return (
      <section aria-labelledby="cartao-erro">
        <h1 id="cartao-erro">Cartão pós-vacina</h1>
        <p role="alert">
          {slug
            ? `Não encontramos a vacina “${slug}” nas fichas do manual. Confira o endereço ou abra o cartão a partir da ficha da vacina.`
            : "Nenhuma vacina foi indicada. Abra o cartão a partir da ficha da vacina."}
        </p>
        <Link href="/" className="btn btn-primary">
          Ir para a busca de vacinas
        </Link>
      </section>
    );
  }

  return <CartaoFluxo cartao={montarCartao(ficha)} nomeVacina={ficha.nome} />;
}

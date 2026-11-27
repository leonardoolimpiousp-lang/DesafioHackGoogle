import Link from "next/link";

export default function VacinaNaoEncontrada() {
  return (
    <>
      <h1>Vacina não encontrada</h1>
      <p>Esta ficha não existe no manual. Confira o endereço ou busque a vacina pelo nome, sigla ou doença.</p>
      <Link href="/" className="btn btn-primary">
        Buscar vacina
      </Link>
    </>
  );
}

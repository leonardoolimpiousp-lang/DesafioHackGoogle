import { listarFichas } from "@/lib/fichas";
import type { ItemBusca } from "@/lib/busca";
import Inicio from "@/components/profissional/Inicio";

export default function Home() {
  // Só os campos da busca vão para o cliente.
  const itens: ItemBusca[] = listarFichas().map(({ slug, nome, sigla, apelidos, publicos }) => ({
    slug,
    nome,
    sigla,
    apelidos,
    publicos,
  }));
  return <Inicio itens={itens} />;
}

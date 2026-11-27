import { beforeAll, describe, expect, it } from "vitest";
import { listarFichas } from "@/lib/fichas";
import { CAMPOS_FICHA, ROTULO_CAMPO, type RespostaRAG } from "@/lib/types";
import {
  extrairNumeros,
  gerarTelaPaciente,
  montarFonte,
  numerosNovos,
  sanearSaidaModelo,
  telaDeterministica,
  type FonteMontada,
} from "./paciente";

beforeAll(() => {
  process.env.VACINAI_MOCK = "1";
});

const resposta: RespostaRAG = {
  resposta:
    "Em menores de 2 anos, não aplicar tríplice viral e febre amarela no mesmo dia. O intervalo é de 30 dias, mínimo de 15 dias.",
  citacoes: [{ secao: "12.2.12", pagina: 205, paginaFim: 206 }],
  consta_no_manual: true,
  confianca: "alta",
};

const fonte: FonteMontada = { titulo: "Orientação sobre a vacina", texto: resposta.resposta, paginasFonte: [205, 206] };

describe("guarda anti-acréscimo de números", () => {
  it("extrai dígitos, decimais e números por extenso", () => {
    expect([...extrairNumeros("0,5 mL aos 15 meses, trinta dias, duas doses")].sort()).toEqual(
      ["0.5", "15", "2", "30"].sort(),
    );
  });

  it("aceita números da fonte (inclusive por extenso) e acusa números novos", () => {
    expect(numerosNovos("Espere trinta dias. No mínimo 15.", resposta.resposta)).toEqual([]);
    expect(numerosNovos("Volte em 60 dias.", resposta.resposta)).toEqual(["60"]);
    expect(numerosNovos("Tome três doses.", resposta.resposta)).toEqual(["3"]);
  });

  it("saída do modelo com número inventado cai no fallback (null)", () => {
    const tela = sanearSaidaModelo(
      { titulo: "Duas vacinas", blocos: [{ pictograma: "calendario", texto: "Espere 45 dias entre as vacinas." }] },
      fonte,
      "bem-simples",
    );
    expect(tela).toBeNull();
  });

  it("saída válida mantém pictograma da lista, descarta o de fora e usa páginas da fonte", () => {
    const tela = sanearSaidaModelo(
      {
        titulo: "Duas vacinas",
        blocos: [
          { pictograma: "calendario", texto: "Espere 30 dias entre as duas vacinas." },
          { pictograma: "foguete", texto: "Nunca no mesmo dia antes dos 2 anos." },
        ],
      },
      fonte,
      "bem-simples",
    );
    expect(tela).not.toBeNull();
    expect(tela!.blocos.map((b) => b.pictograma)).toEqual(["calendario", null]);
    expect(tela!.paginasFonte).toEqual([205, 206]);
  });
});

describe("fallback determinístico", () => {
  it("uma frase por bloco, sem pictograma", () => {
    const tela = telaDeterministica(fonte, "simples");
    expect(tela.blocos).toHaveLength(2);
    expect(tela.blocos.every((b) => b.pictograma === null)).toBe(true);
  });

  it("monta a fonte da ficha só com campos consta:true e páginas das citações", () => {
    // Deriva o esperado da própria ficha: funciona com o fixture e com a extração real.
    const ficha = listarFichas()[0]!;
    const f = montarFonte({ tipo: "ficha", slug: ficha.slug });
    expect(f).not.toBeNull();
    expect(f!.titulo).toBe(ficha.nome);
    const paginas = new Set<number>();
    for (const campo of CAMPOS_FICHA) {
      const v = ficha.campos[campo];
      const rotulo = new RegExp(`^${ROTULO_CAMPO[campo]}:`, "m");
      if (v.consta) {
        expect(f!.texto).toMatch(rotulo);
        paginas.add(v.citacao.pagina);
        if (v.citacao.paginaFim && v.citacao.paginaFim > v.citacao.pagina) paginas.add(v.citacao.paginaFim);
      } else {
        expect(f!.texto).not.toMatch(rotulo);
      }
    }
    expect(f!.paginasFonte).toEqual([...paginas].sort((a, b) => a - b));
    expect(montarFonte({ tipo: "ficha", slug: "nao-existe" })).toBeNull();
  });

  it("modo mock usa o fallback e páginas das citações da resposta", async () => {
    const r = await gerarTelaPaciente({ tipo: "resposta", pergunta: "pergunta", resposta }, "bem-simples");
    expect(r?.origem).toBe("deterministica");
    expect(r?.tela.paginasFonte).toEqual([205, 206]);
  });
});

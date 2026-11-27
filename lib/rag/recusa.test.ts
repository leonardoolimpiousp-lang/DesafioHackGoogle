import { describe, expect, it } from "vitest";
import { MENSAGEM_RECUSA, respostaRecusa } from "./recusa";

describe("recusa", () => {
  it("não contém dígitos nem números por extenso de dose/idade/intervalo", () => {
    expect(MENSAGEM_RECUSA).not.toMatch(/\d/);
    expect(MENSAGEM_RECUSA.toLowerCase()).not.toMatch(/\b(dose|doses|dias|meses|anos|intervalo)\b/);
  });

  it("indica onde procurar", () => {
    expect(MENSAGEM_RECUSA).toMatch(/Calendário Nacional/);
    expect(MENSAGEM_RECUSA).toMatch(/notas técnicas/);
    expect(MENSAGEM_RECUSA).toMatch(/coordenação de imunização/);
  });

  it("tem consta_no_manual=false e nenhuma citação", () => {
    const r = respostaRecusa();
    expect(r.consta_no_manual).toBe(false);
    expect(r.citacoes).toEqual([]);
    expect(r.confianca).toBe("baixa");
  });
});

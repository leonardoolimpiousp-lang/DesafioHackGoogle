/**
 * Passagem do Modo Profissional para o Modo Paciente.
 * - Ficha: URL compartilhável /paciente?ficha=<slug>
 * - Resposta da pergunta livre: sessionStorage (não vai para a URL; pode ter texto livre)
 */
import type { FontePaciente } from "./types";

const CHAVE = "vacinai:fonte-paciente";

export function urlPaciente(fonte: FontePaciente): string {
  if (fonte.tipo === "ficha") return `/paciente?ficha=${encodeURIComponent(fonte.slug)}`;
  return "/paciente?origem=resposta";
}

/** Chamar no cliente antes de navegar para urlPaciente(fonte). */
export function salvarFontePaciente(fonte: FontePaciente): void {
  if (fonte.tipo === "resposta") sessionStorage.setItem(CHAVE, JSON.stringify(fonte));
}

/** Lê a fonte no cliente a partir dos searchParams + sessionStorage. */
export function lerFontePaciente(params: URLSearchParams): FontePaciente | null {
  const slug = params.get("ficha");
  if (slug) return { tipo: "ficha", slug };
  if (params.get("origem") === "resposta") {
    const bruto = sessionStorage.getItem(CHAVE);
    if (!bruto) return null;
    try {
      return JSON.parse(bruto) as FontePaciente;
    } catch {
      return null;
    }
  }
  return null;
}

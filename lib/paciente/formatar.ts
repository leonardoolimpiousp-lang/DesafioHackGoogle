/**
 * Formatação de datas e páginas para o Modo Paciente.
 * Datas trafegam como ISO "AAAA-MM-DD" (valor do <input type="date">) e aparecem como "DD/MM/AAAA".
 */

const ISO_DATA = /^(\d{4})-(\d{2})-(\d{2})$/;

/** true se for uma data de calendário real no formato AAAA-MM-DD. */
export function ehDataIso(valor: string): boolean {
  const m = ISO_DATA.exec(valor);
  if (!m) return false;
  const [ano, mes, dia] = [Number(m[1]), Number(m[2]), Number(m[3])];
  const d = new Date(Date.UTC(ano, mes - 1, dia));
  return d.getUTCFullYear() === ano && d.getUTCMonth() === mes - 1 && d.getUTCDate() === dia;
}

/** "2027-03-15" → "15/03/2027". Lança erro se a data for inválida (nunca "adivinha"). */
export function formatarDataBR(iso: string): string {
  if (!ehDataIso(iso)) throw new Error(`Data inválida: ${iso}`);
  const [ano, mes, dia] = iso.split("-");
  return `${dia}/${mes}/${ano}`;
}

/** [287, 83, 84, 84] → "83, 84 e 287". Ordena e remove repetidas. */
export function formatarPaginas(paginas: readonly number[]): string {
  const unicas = [...new Set(paginas)].sort((a, b) => a - b).map(String);
  if (unicas.length <= 1) return unicas.join("");
  return `${unicas.slice(0, -1).join(", ")} e ${unicas[unicas.length - 1]}`;
}

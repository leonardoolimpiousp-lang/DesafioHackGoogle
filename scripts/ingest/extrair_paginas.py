#!/usr/bin/env python3
"""
Etapa 1 da ingestão: extrai o texto do manual página a página e descobre a
página IMPRESSA (a que o profissional vê no papel) de cada página do PDF.

Saída: data/ingest/paginas.json
  [{ "pdf": 204, "impressa": 203, "impressa_inferida": false, "texto": "..." }, ...]

- Texto extraído com `pdftotext -layout` (poppler), sem nenhuma alteração.
- O número impresso é lido do rodapé (última linha não vazia contendo só
  dígitos) ou, se não houver, do cabeçalho (primeira linha não vazia).
- Páginas sem número (capa, ficha catalográfica, sumário…) recebem um valor
  interpolado a partir do deslocamento PDF→impressa das vizinhas e ficam
  marcadas com "impressa_inferida": true. Elas nunca devem ser citadas.

Uso:
  python3 scripts/ingest/extrair_paginas.py [caminho/do/manual.pdf]
  (padrão: $MANUAL_PDF_PATH ou ../manual-de-normas-e-procedimentos-para-vacinacao.pdf)
"""
from __future__ import annotations

import json
import os
import re
import subprocess
import sys

from comum import RAIZ, PDFTOTEXT, caminho_pdf

SAIDA = os.path.join(RAIZ, "data", "ingest", "paginas.json")
NUM_RE = re.compile(r"^\s*(\d{1,3})\s*$")


def total_paginas(pdf: str) -> int:
    pdfinfo = os.path.join(os.path.dirname(PDFTOTEXT), "pdfinfo")
    out = subprocess.run([pdfinfo, pdf], capture_output=True, text=True, check=True).stdout
    m = re.search(r"^Pages:\s+(\d+)", out, re.M)
    if not m:
        raise SystemExit("Não foi possível ler o número de páginas do PDF.")
    return int(m.group(1))


def texto_pagina(pdf: str, n: int) -> str:
    return subprocess.run(
        [PDFTOTEXT, "-layout", "-enc", "UTF-8", "-f", str(n), "-l", str(n), pdf, "-"],
        capture_output=True,
        text=True,
        check=True,
    ).stdout


def numero_impresso(texto: str) -> int | None:
    linhas = [l for l in texto.splitlines() if l.strip()]
    if not linhas:
        return None
    # Rodapé primeiro (padrão do manual), depois cabeçalho.
    for linha in (linhas[-1], linhas[0]):
        m = NUM_RE.match(linha)
        if m:
            return int(m.group(1))
    return None


def interpolar(paginas: list[dict]) -> None:
    """Preenche páginas sem número usando o deslocamento da vizinha mais próxima."""
    conhecidas = [(p["pdf"], p["pdf"] - p["impressa"]) for p in paginas if p["impressa"] is not None]
    if not conhecidas:
        raise SystemExit("Nenhuma página com número impresso detectado.")
    for p in paginas:
        if p["impressa"] is not None:
            continue
        # deslocamento da página numerada mais próxima (empate: a anterior)
        _, desloc = min(conhecidas, key=lambda c: (abs(c[0] - p["pdf"]), c[0] > p["pdf"]))
        p["impressa"] = p["pdf"] - desloc
        p["impressa_inferida"] = True


def validar_sequencia(paginas: list[dict]) -> list[str]:
    """Avisa quando o número detectado salta de forma inesperada (falso positivo no rodapé)."""
    avisos = []
    detectadas = [p for p in paginas if not p["impressa_inferida"]]
    for a, b in zip(detectadas, detectadas[1:]):
        if (b["impressa"] - a["impressa"]) != (b["pdf"] - a["pdf"]):
            avisos.append(
                f"salto de numeração: PDF {a['pdf']}→{a['impressa']} e PDF {b['pdf']}→{b['impressa']}"
            )
    return avisos


def main() -> None:
    pdf = caminho_pdf(sys.argv[1] if len(sys.argv) > 1 else None)
    n = total_paginas(pdf)
    paginas = []
    for i in range(1, n + 1):
        texto = texto_pagina(pdf, i)
        num = numero_impresso(texto)
        paginas.append({"pdf": i, "impressa": num, "impressa_inferida": num is None, "texto": texto})
    interpolar(paginas)
    avisos = validar_sequencia(paginas)

    os.makedirs(os.path.dirname(SAIDA), exist_ok=True)
    with open(SAIDA, "w", encoding="utf-8") as f:
        json.dump(paginas, f, ensure_ascii=False, indent=1)

    inferidas = [p["pdf"] for p in paginas if p["impressa_inferida"]]
    deslocs = sorted({p["pdf"] - p["impressa"] for p in paginas if not p["impressa_inferida"]})
    print(f"{n} páginas extraídas → {os.path.relpath(SAIDA, RAIZ)}")
    print(f"deslocamentos PDF−impressa detectados: {deslocs}")
    print(f"páginas sem número (impressa inferida): {len(inferidas)} → PDF {inferidas}")
    for a in avisos:
        print("AVISO:", a)


if __name__ == "__main__":
    main()

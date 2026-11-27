"""
Utilitários compartilhados da pipeline de ingestão (só stdlib).

Regra de fidelidade: as funções de limpeza aqui só mexem em espaços, quebras
de linha, hifenização de fim de linha, glifos de marcador (bullet) e no "o"
sobrescrito de graus (+2oC → +2°C). Nunca alteram palavras.
"""
from __future__ import annotations

import json
import os
import re
import unicodedata
from dataclasses import dataclass

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
PDFTOTEXT = "/opt/homebrew/bin/pdftotext"
PAGINAS_JSON = os.path.join(RAIZ, "data", "ingest", "paginas.json")
NOME_PDF = "manual-de-normas-e-procedimentos-para-vacinacao.pdf"

# Espelha DOCUMENTO_MANUAL de lib/types.ts (não editar sem combinar com o time).
DOCUMENTO_ID = "manual-normas-vacinacao"
DOCUMENTO_VERSAO = "2024-2ed-rev"

# Cabeçalhos corridos do manual (páginas ímpares/pares).
CABECALHOS = (
    "MANUAL DE NORMAS E PROCEDIMENTOS PARA VACINAÇÃO",
    "SECRETARIA DE VIGILÂNCIA EM SAÚDE E AMBIENTE/MS",
)

# Glifos de marcador que o pdftotext devolve da fonte de símbolos do InDesign.
BULLETS = "\x83\uf0a7\uf06e\uf0b7\uf0d8\uf0fc\u25aa\u25cf\u2022\u27a2"


def caminho_pdf(arg: str | None = None) -> str:
    candidatos = [
        arg,
        os.environ.get("MANUAL_PDF_PATH"),
        os.path.join(RAIZ, NOME_PDF),
        # worktree em <projeto>/.claude/worktrees/<nome> → PDF na raiz do projeto
        os.path.abspath(os.path.join(RAIZ, "..", "..", "..", NOME_PDF)),
    ]
    for c in candidatos:
        if c and os.path.isfile(c):
            return os.path.abspath(c)
    raise SystemExit(
        "PDF do manual não encontrado. Passe o caminho como argumento ou defina MANUAL_PDF_PATH."
    )


def carregar_paginas() -> list[dict]:
    if not os.path.isfile(PAGINAS_JSON):
        raise SystemExit("data/ingest/paginas.json não existe. Rode antes: python3 scripts/ingest/extrair_paginas.py")
    with open(PAGINAS_JSON, encoding="utf-8") as f:
        return json.load(f)


def linhas_corpo(texto: str) -> list[str]:
    """
    Linhas da página sem cabeçalho corrido, sem número de página e com a
    indentação comum removida (o -layout desloca páginas pares/ímpares).
    Linhas vazias são preservadas (servem para separar parágrafos/caixas).
    """
    linhas = texto.replace("\f", "").splitlines()
    # remove cabeçalho corrido e número de página (só nas bordas da página)
    def eh_borda(l: str) -> bool:
        s = l.strip()
        return s in CABECALHOS or bool(re.fullmatch(r"\d{1,3}", s))

    while linhas and (not linhas[0].strip() or eh_borda(linhas[0])):
        linhas.pop(0)
    while linhas and (not linhas[-1].strip() or eh_borda(linhas[-1])):
        linhas.pop()
    indent = min((len(l) - len(l.lstrip(" ")) for l in linhas if l.strip()), default=0)
    return [l[indent:].rstrip() for l in linhas]


def limpar_glifos(s: str) -> str:
    s = re.sub(f"[{BULLETS}]", "•", s)
    s = re.sub(r"(\d)\s?o\s?C\b", r"\1°C", s)  # +2oC → +2°C (o sobrescrito)
    s = s.replace("­", "")  # hífen condicional
    return s


@dataclass
class Linha:
    """Uma linha do corpo do manual com a página IMPRESSA de onde veio."""
    pagina: int
    texto: str  # já sem cabeçalho/rodapé e com indentação comum removida
    quebra: bool = False  # marcador artificial de fim de página (sem texto)

    @property
    def s(self) -> str:
        return self.texto.strip()


def paragrafos(linhas: list[Linha]) -> list[tuple[str, int, int]]:
    """
    Junta linhas de texto corrido em parágrafos, guardando as páginas:
    - hifenização de fim de linha ("conco-" + "mitante" → "concomitante");
    - marcadores (•, ▶, a), 1), 1.) começam nova linha;
    - linha em branco = quebra de parágrafo; fim de página NÃO quebra parágrafo.
    Retorna [(texto, pagina_ini, pagina_fim)].
    """
    saida: list[tuple[str, int, int]] = []
    atual, ini, fim = "", 0, 0
    # largura típica da linha justificada: linha anterior curta terminando em
    # "." ou ":" indica fim de parágrafo/subtítulo mesmo sem linha em branco
    tams = sorted(len(l.s) for l in linhas if l.s)
    largura = max(50, tams[int(len(tams) * 0.9)] if tams else 0)
    anterior = ""

    def fecha() -> None:
        nonlocal atual
        if atual:
            saida.append((atual, ini, fim))
            atual = ""

    for ln in linhas:
        if ln.quebra:
            # fim de página com frase terminada: a página seguinte começa novo parágrafo
            if re.search(r"[.:;]$", atual):
                anterior = "."
            continue
        l = limpar_glifos(ln.texto).strip()
        if not l:
            fecha()
            anterior = ""
            continue
        l = re.sub(r"\s{2,}", " ", l)
        inicia_item = bool(re.match(r"^(•|▶|[a-z]\)\s|\d{1,2}[.)]\s)", l))
        fim_curto = bool(re.search(r"[.:]$", anterior)) and len(anterior) < 0.8 * largura
        anterior = ln.s
        if atual and (inicia_item or (fim_curto and re.match(r"^[A-ZÀ-Ú]", l))):
            fecha()
        if not atual:
            atual, ini, fim = l, ln.pagina, ln.pagina
            continue
        if re.search(r"[A-Za-zÀ-ÿ]-$", atual) and re.match(r"^[a-zà-ÿ]", l):
            atual = atual[:-1] + l
        elif atual.endswith("-") and l.startswith("-"):
            # "recém-" + "-nascidas": hífen repetido na quebra de palavra composta
            atual = atual + l[1:]
        elif atual.endswith("-") and not atual.endswith(" -"):
            # "anti-" + "TNFs": hífen de palavra composta antes de maiúscula/dígito
            atual = atual + l
        else:
            atual = atual + " " + l
        fim = ln.pagina
    fecha()
    return saida


def juntar_linhas(linhas: list[Linha]) -> str:
    return "\n".join(p[0] for p in paragrafos(linhas))


def normalizar(s: str) -> str:
    """Normalização agressiva só para COMPARAR textos (verificação de citações)."""
    s = limpar_glifos(s)
    s = unicodedata.normalize("NFKD", s)
    s = "".join(c for c in s if not unicodedata.combining(c))
    s = s.lower()
    s = re.sub(r"[^a-z0-9]+", "", s)  # remove espaços, hífens e pontuação
    return s


def mapa_impressa(paginas: list[dict]) -> dict[int, dict]:
    return {p["impressa"]: p for p in paginas if not p["impressa_inferida"]}

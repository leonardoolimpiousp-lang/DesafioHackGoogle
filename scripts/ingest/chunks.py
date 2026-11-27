#!/usr/bin/env python3
"""
Etapa 2 da ingestão: divide o manual inteiro em chunks para o RAG
(data/chunks.json, formato ChunkManual[] de lib/types.ts).

Regras:
- Fronteira = seção numerada do sumário ("9.4.3", "12.2.12"…), "Apresentação",
  "Glossário" e "Apêndice X". Um chunk NUNCA cruza seção.
- Quadros e figuras viram chunks próprios (secao_id "Quadro 19"), com o título
  vindo da lista de quadros do manual.
- Nas fichas do cap. 12 (12.2.1–12.2.21) o chunk também não cruza o subtítulo
  ("Conservação:", "Indicação:"…) e recebe vacina_slug + campo.
- Tamanho alvo ~500–800 tokens (≈ 4 caracteres/token), sobreposição ~80 tokens.
- Cabeçalhos e números de página são removidos; o texto é o do manual (mesma
  limpeza das fichas: espaços, hifenização, marcador •, +2oC → +2°C).
- "Referências" (bibliografia) fica de fora: não responde perguntas e polui a busca.
- ids estáveis: s12.2.12-c03, q19-c01, f22-c01, apA-c01, glossario-c01.

Uso: python3 scripts/ingest/chunks.py   (requer data/ingest/paginas.json)
"""
from __future__ import annotations

import json
import os
import re

from comum import DOCUMENTO_ID, DOCUMENTO_VERSAO, RAIZ, carregar_paginas, limpar_glifos, paragrafos
from fichas import CAMPOS_FICHA, VACINAS
from parser_manual import Secao, Segmento, dividir_secoes, ler_lista_quadros

SAIDA = os.path.join(RAIZ, "data", "chunks.json")

CHARS_POR_TOKEN = 4
ALVO = 650 * CHARS_POR_TOKEN  # ~650 tokens
MAXIMO = 800 * CHARS_POR_TOKEN
MINIMO = 500 * CHARS_POR_TOKEN
SOBREPOSICAO = 80 * CHARS_POR_TOKEN

SECOES_EXCLUIDAS = {"Referências"}

Parte = tuple[str, int, int]  # (texto, pagina_ini, pagina_fim)


def id_base(secao_id: str) -> str:
    if re.fullmatch(r"\d+(\.\d+)*", secao_id):
        return f"s{secao_id}"
    m = re.fullmatch(r"(Quadro|Figura) (\d+)", secao_id)
    if m:
        return ("q" if m.group(1) == "Quadro" else "f") + m.group(2)
    m = re.fullmatch(r"Apêndice ([A-Z])", secao_id)
    if m:
        return f"ap{m.group(1)}"
    return re.sub(r"[^a-z0-9]+", "-", secao_id.lower().replace("ê", "e").replace("á", "a").replace("ç", "c").replace("ã", "a")).strip("-")


def frases(texto: str) -> list[str]:
    """Quebra um parágrafo longo em frases (sem perder caracteres)."""
    partes = re.split(r"(?<=[.;:!?])\s+(?=[A-ZÀ-Ú0-9•▶(])", texto)
    return [p for p in partes if p]


def quebrar_grandes(partes: list[Parte]) -> list[Parte]:
    saida: list[Parte] = []
    for texto, a, b in partes:
        if len(texto) <= MAXIMO:
            saida.append((texto, a, b))
            continue
        buf = ""
        for f in frases(texto):
            if buf and len(buf) + 1 + len(f) > ALVO:
                saida.append((buf, a, b))
                buf = f
            else:
                buf = f"{buf} {f}".strip()
            while len(buf) > MAXIMO:  # frase gigante (tabela/lista sem pontuação)
                corte = buf.rfind(" ", 0, ALVO) or ALVO
                saida.append((buf[:corte], a, b))
                buf = buf[corte:].strip()
        if buf:
            saida.append((buf, a, b))
    return saida


def empacotar(partes: list[Parte]) -> list[tuple[str, int, int]]:
    """Agrupa partes consecutivas em chunks de ~ALVO caracteres com sobreposição."""
    partes = quebrar_grandes(partes)
    chunks: list[tuple[str, int, int]] = []
    i = 0
    while i < len(partes):
        grupo: list[Parte] = []
        tam = 0
        j = i
        while j < len(partes):
            t = partes[j][0]
            if grupo and tam + len(t) + 1 > MAXIMO:
                break
            if grupo and tam >= ALVO:
                break
            grupo.append(partes[j])
            tam += len(t) + 1
            j += 1
        # evita sobra minúscula no fim: se o resto cabe no máximo, junta
        resto = sum(len(p[0]) + 1 for p in partes[j:])
        if 0 < resto < MINIMO // 3 and tam + resto <= MAXIMO:
            grupo += partes[j:]
            j = len(partes)
        texto = "\n".join(p[0] for p in grupo)
        chunks.append((texto, min(p[1] for p in grupo), max(p[2] for p in grupo)))
        if j >= len(partes):
            break
        # sobreposição: recua partes do fim do grupo até ~SOBREPOSICAO caracteres
        k, acum = j, 0
        while k - 1 > i and acum + len(partes[k - 1][0]) <= SOBREPOSICAO:
            k -= 1
            acum += len(partes[k][0]) + 1
        if k == j and len(partes[j - 1][0]) > SOBREPOSICAO and j - 1 > i:
            # última parte grande: usa as últimas frases dela como sobreposição
            ult = partes[j - 1]
            cauda = ""
            for f in reversed(frases(ult[0])):
                if len(cauda) + len(f) + 1 > SOBREPOSICAO:
                    break
                cauda = f"{f} {cauda}".strip()
            if cauda:
                partes.insert(j, (cauda, ult[1], ult[2]))
                k = j
        i = k
    return chunks


def texto_quadro(seg: Segmento) -> list[Parte]:
    """Quadro/figura: preserva as linhas (colunas separadas por ' | ')."""
    saida: list[Parte] = []
    for ln in seg.linhas:
        if ln.quebra or not ln.s:
            continue
        t = limpar_glifos(ln.s)
        t = re.sub(r"\s{2,}", " | ", t)
        saida.append((t, ln.pagina, ln.pagina))
    # junta linhas em blocos para não gerar uma "parte" por linha
    blocos: list[Parte] = []
    for t, a, b in saida:
        if blocos and len(blocos[-1][0]) + len(t) < ALVO:
            bt, ba, _ = blocos[-1]
            blocos[-1] = (bt + "\n" + t, ba, b)
        else:
            blocos.append((t, a, b))
    return blocos


def main() -> None:
    paginas = carregar_paginas()
    secoes, avisos = dividir_secoes(paginas)
    titulos_quadros = ler_lista_quadros(paginas)
    for a in avisos:
        print("AVISO:", a)

    saida: list[dict] = []

    def emitir(base: str, secao_id: str, titulo: str, slug: str | None, campo: str | None,
               pedacos: list[tuple[str, int, int]], contador: dict[str, int]) -> None:
        for texto, a, b in pedacos:
            contador[base] = contador.get(base, 0) + 1
            saida.append({
                "id": f"{base}-c{contador[base]:02d}",
                "documento_id": DOCUMENTO_ID,
                "versao": DOCUMENTO_VERSAO,
                "secao_id": secao_id,
                "secao_titulo": titulo,
                "pagina_ini": a,
                "pagina_fim": b,
                "vacina_slug": slug,
                "campo": campo,
                "texto": texto,
            })

    contador: dict[str, int] = {}
    for sec in secoes:
        if sec.id in SECOES_EXCLUIDAS:
            continue
        slug = VACINAS[sec.id][0] if sec.eh_ficha else None
        titulo = sec.titulo if sec.id == sec.titulo else f"{sec.id} {sec.titulo}"
        base = id_base(sec.id)
        if sec.eh_ficha:
            # um grupo por campo (segmentos consecutivos do mesmo campo se juntam)
            grupos: list[tuple[str | None, list[Parte]]] = []
            for seg in sec.segmentos:
                if seg.tipo == "quadro":
                    continue
                campo = seg.chave if seg.chave in CAMPOS_FICHA else None
                pars = paragrafos(seg.linhas)  # com o rótulo do manual ("Conservação: …")
                if grupos and grupos[-1][0] == campo and seg.rotulo is None:
                    grupos[-1][1].extend(pars)
                else:
                    grupos.append((campo, pars))
            for campo, pars in grupos:
                if pars:
                    emitir(base, sec.id, titulo, slug, campo, empacotar(pars), contador)
        else:
            pars: list[Parte] = []
            for seg in sec.segmentos:
                if seg.tipo == "texto":
                    pars.extend(paragrafos(seg.linhas))
            if pars:
                emitir(base, sec.id, titulo, None, None, empacotar(pars), contador)

        for seg in sec.segmentos:
            if seg.tipo != "quadro" or not seg.quadro_id:
                continue
            qid = seg.quadro_id
            nome = titulos_quadros.get(qid, ("", 0))[0]
            qtitulo = f"{qid} – {nome}" if nome else qid
            emitir(id_base(qid), qid, qtitulo, slug, None, empacotar(texto_quadro(seg)), contador)

    with open(SAIDA, "w", encoding="utf-8") as f:
        json.dump(saida, f, ensure_ascii=False, indent=1)
        f.write("\n")

    tams = sorted(len(c["texto"]) // CHARS_POR_TOKEN for c in saida)
    ids = [c["id"] for c in saida]
    assert len(ids) == len(set(ids)), "ids de chunk duplicados"
    print(f"{len(saida)} chunks → {os.path.relpath(SAIDA, RAIZ)}")
    print(f"tokens (aprox.): min {tams[0]}, mediana {tams[len(tams)//2]}, máx {tams[-1]}")
    print(f"chunks com vacina_slug: {sum(1 for c in saida if c['vacina_slug'])}; "
          f"com campo: {sum(1 for c in saida if c['campo'])}; "
          f"quadros/figuras: {sum(1 for c in saida if c['secao_id'].startswith(('Quadro', 'Figura')))}")


if __name__ == "__main__":
    main()

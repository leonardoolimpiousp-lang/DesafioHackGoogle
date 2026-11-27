#!/usr/bin/env python3
"""
Etapa 4 da ingestão: verifica a fidelidade de data/fichas.json e data/chunks.json
contra o texto extraído do PDF (data/ingest/paginas.json).

Checagens (falha = exit 1):
- 21 fichas, slugs únicos, todos os campos de CAMPOS_FICHA presentes;
- nenhum campo consta:true com texto vazio; nenhum resquício de fixture;
- SCR (triplice-viral) na seção 12.2.12, páginas 203–206;
- TODAS as citações das fichas: cada parágrafo do texto (normalizado) aparece
  no texto da página impressa citada (ou no intervalo pagina..paginaFim);
- chunks: ids únicos, metadados válidos, tamanho ≤ ~800 tokens e, numa amostra
  de 20 chunks (e depois em todos), cada parágrafo aparece nas páginas indicadas.
Imprime o resumo de campos consta:false por vacina.

Uso: python3 scripts/ingest/verificar.py
"""
from __future__ import annotations

import json
import os
import random
import sys

from comum import DOCUMENTO_ID, DOCUMENTO_VERSAO, RAIZ, carregar_paginas, linhas_corpo, normalizar

CAMPOS_FICHA = [
    "indicacao", "idadeMinima", "esquema", "contraindicacoes", "precaucoes", "via",
    "conservacao", "preparo", "simultaneidade", "aposAdministracao", "apresentacao", "composicao",
]
PUBLICOS = {"crianca", "adolescente", "adulto", "gestante", "idoso"}

erros: list[str] = []


def erro(msg: str) -> None:
    erros.append(msg)


def main() -> None:
    paginas = carregar_paginas()
    # texto normalizado de cada página impressa (sem cabeçalho/rodapé corridos)
    norm_pag: dict[int, str] = {
        p["impressa"]: normalizar("\n".join(linhas_corpo(p["texto"])))
        for p in paginas
        if not p["impressa_inferida"]
    }

    def aparece(trecho: str, ini: int, fim: int) -> bool:
        alvo = normalizar(trecho)
        if not alvo:
            return True
        janela = "".join(norm_pag.get(n, "") for n in range(ini, fim + 1))
        return alvo in janela

    # ------------------------------------------------------------ fichas
    with open(os.path.join(RAIZ, "data", "fichas.json"), encoding="utf-8") as f:
        fichas = json.load(f)

    if len(fichas) != 21:
        erro(f"esperadas 21 fichas, há {len(fichas)}")
    slugs = [x["slug"] for x in fichas]
    if len(set(slugs)) != len(slugs):
        erro("slugs duplicados")

    n_citacoes = 0
    for fi in fichas:
        s = fi["slug"]
        if fi.get("documentoId") != DOCUMENTO_ID or fi.get("versao") != DOCUMENTO_VERSAO:
            erro(f"{s}: documentoId/versao divergentes de DOCUMENTO_MANUAL")
        if not fi.get("apelidos"):
            erro(f"{s}: sem apelidos")
        if not set(fi.get("publicos", [])) <= PUBLICOS or not fi.get("publicos"):
            erro(f"{s}: publicos inválidos {fi.get('publicos')}")
        if set(fi["campos"]) != set(CAMPOS_FICHA):
            erro(f"{s}: campos diferentes de CAMPOS_FICHA: {sorted(set(fi['campos']) ^ set(CAMPOS_FICHA))}")
        for campo, v in fi["campos"].items():
            if not v.get("consta"):
                if set(v) != {"consta"}:
                    erro(f"{s}.{campo}: consta:false com outras chaves")
                continue
            texto = v.get("texto", "")
            if not texto.strip():
                erro(f"{s}.{campo}: consta:true com texto vazio")
                continue
            if "FIXTURE" in texto:
                erro(f"{s}.{campo}: texto de fixture")
            c = v["citacao"]
            ini, fim = c["pagina"], c.get("paginaFim", c["pagina"])
            if c["secao"] != fi["secao"]:
                erro(f"{s}.{campo}: citação na seção {c['secao']} ≠ {fi['secao']}")
            if not (fi["paginaIni"] <= ini <= fim <= fi["paginaFim"]):
                erro(f"{s}.{campo}: páginas {ini}–{fim} fora da ficha {fi['paginaIni']}–{fi['paginaFim']}")
            n_citacoes += 1
            for par in texto.split("\n"):
                if not aparece(par, ini, fim):
                    erro(f"{s}.{campo}: trecho não encontrado nas p. {ini}–{fim}: {par[:80]!r}")

    scr = next((x for x in fichas if x["slug"] == "triplice-viral"), None)
    if not scr:
        erro("ficha triplice-viral (SCR) ausente")
    elif (scr["secao"], scr["paginaIni"], scr["paginaFim"]) != ("12.2.12", 203, 206):
        erro(f"SCR: esperado 12.2.12 p.203–206, obtido {scr['secao']} p.{scr['paginaIni']}–{scr['paginaFim']}")

    # ------------------------------------------------------------ chunks
    with open(os.path.join(RAIZ, "data", "chunks.json"), encoding="utf-8") as f:
        chunks = json.load(f)
    ids = [c["id"] for c in chunks]
    if len(ids) != len(set(ids)):
        erro("chunks com id duplicado")
    chaves = {"id", "documento_id", "versao", "secao_id", "secao_titulo", "pagina_ini", "pagina_fim",
              "vacina_slug", "campo", "texto"}
    for c in chunks:
        if set(c) != chaves:
            erro(f"chunk {c.get('id')}: chaves {sorted(set(c) ^ chaves)}")
        if c["documento_id"] != DOCUMENTO_ID or c["versao"] != DOCUMENTO_VERSAO:
            erro(f"chunk {c['id']}: documento/versão divergentes")
        if c["campo"] is not None and c["campo"] not in CAMPOS_FICHA:
            erro(f"chunk {c['id']}: campo inválido {c['campo']}")
        if c["vacina_slug"] is not None and c["vacina_slug"] not in slugs:
            erro(f"chunk {c['id']}: vacina_slug inexistente {c['vacina_slug']}")
        if c["campo"] is not None and c["vacina_slug"] is None:
            erro(f"chunk {c['id']}: campo sem vacina_slug")
        if not c["texto"].strip() or c["pagina_ini"] > c["pagina_fim"]:
            erro(f"chunk {c['id']}: texto vazio ou páginas invertidas")
        if len(c["texto"]) > 820 * 4:
            erro(f"chunk {c['id']}: {len(c['texto']) // 4} tokens (> 800)")

    def confere_chunk(c: dict) -> list[str]:
        falhas = []
        for par in c["texto"].split("\n"):
            if not aparece(par, c["pagina_ini"], c["pagina_fim"]):
                falhas.append(par[:80])
        return falhas

    amostra = random.Random(42).sample(chunks, 20)
    print("Amostra de 20 chunks (página conferida):")
    for c in amostra:
        falhas = confere_chunk(c)
        print(f"  {'OK ' if not falhas else 'ERRO'} {c['id']:18} p.{c['pagina_ini']}–{c['pagina_fim']}  {c['secao_titulo'][:55]}")
        for fa in falhas:
            erro(f"chunk {c['id']}: trecho fora das p. {c['pagina_ini']}–{c['pagina_fim']}: {fa!r}")
    restantes = [c for c in chunks if c not in amostra]
    ruins = [c["id"] for c in restantes if confere_chunk(c)]
    for r in ruins:
        erro(f"chunk {r}: trecho fora das páginas indicadas")

    # ------------------------------------------------------------ resumo
    print(f"\n{len(fichas)} fichas, {n_citacoes} citações conferidas; {len(chunks)} chunks conferidos.")
    print("\nCampos consta:false por vacina:")
    for fi in fichas:
        falta = [k for k in CAMPOS_FICHA if not fi["campos"][k]["consta"]]
        print(f"  {fi['secao']:8} {fi['slug']:20} {', '.join(falta) or '—'}")

    if erros:
        print(f"\nFALHOU: {len(erros)} problema(s)")
        for e in erros[:60]:
            print("  -", e)
        sys.exit(1)
    print("\nOK: todas as verificações passaram.")


if __name__ == "__main__":
    main()

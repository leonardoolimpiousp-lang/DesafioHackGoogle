#!/usr/bin/env python3
"""
Etapa 3 da ingestão: extrai as 21 fichas de vacina (seções 12.2.1–12.2.21)
para data/fichas.json no formato FichaVacina[] (lib/types.ts).

Fidelidade: todo "texto" é trecho literal do manual. A única limpeza é de
espaços, quebras de linha, hifenização de fim de linha, glifo de marcador (•)
e "o" sobrescrito de graus (+2oC → +2°C). O rótulo do manual ("Indicação:")
não entra no texto, porque a interface já mostra o rótulo do campo.
Campo sem subtítulo correspondente na seção = { "consta": false }.

Curadoria manual (só metadados e seleção, nunca texto):
- slug, apelidos e públicos de cada vacina (tabela VACINAS abaixo);
- idadeMinima: qual frase do manual declara explicitamente a idade inicial.
  A frase é RECORTADA do texto extraído (e verificada); se a âncora não for
  encontrada, o script falha em vez de inventar.

Uso: python3 scripts/ingest/fichas.py   (requer data/ingest/paginas.json)
"""
from __future__ import annotations

import json
import os
import re
import sys

from comum import DOCUMENTO_ID, DOCUMENTO_VERSAO, RAIZ, paragrafos
from parser_manual import Secao, dividir_secoes

SAIDA = os.path.join(RAIZ, "data", "fichas.json")

CAMPOS_FICHA = [
    "indicacao",
    "idadeMinima",
    "esquema",
    "contraindicacoes",
    "precaucoes",
    "via",
    "conservacao",
    "preparo",
    "simultaneidade",
    "aposAdministracao",
    "apresentacao",
    "composicao",
]

TODOS = ["crianca", "adolescente", "adulto", "gestante", "idoso"]

# secao → (slug, apelidos, publicos). Públicos derivados da indicação/esquema da própria seção.
VACINAS: dict[str, tuple[str, list[str], list[str]]] = {
    "12.2.1": ("bcg", ["BCG", "tuberculose", "tuberculose miliar", "tuberculose meníngea", "hanseníase"], ["crianca"]),
    "12.2.2": ("hepatite-b", ["HB", "hepatite B", "hep B", "VHB"], TODOS),
    "12.2.3": (
        "penta",
        ["Penta", "pentavalente", "DTP+Hib+HB", "difteria", "tétano", "coqueluche", "pertussis",
         "hepatite B", "Haemophilus influenzae b", "Hib"],
        ["crianca"],
    ),
    "12.2.4": ("dtp", ["DTP", "tríplice bacteriana", "difteria", "tétano", "coqueluche", "pertussis"], ["crianca"]),
    "12.2.5": ("vip", ["VIP", "pólio inativada", "poliomielite", "paralisia infantil", "Salk"], ["crianca"]),
    "12.2.6": ("vopb", ["VOPb", "VOP", "gotinha", "pólio oral", "poliomielite", "paralisia infantil", "Sabin"], ["crianca"]),
    "12.2.7": (
        "pneumococica-10",
        ["VPC10", "pneumo 10", "pneumocócica conjugada", "pneumonia", "meningite", "otite", "pneumococo"],
        ["crianca"],
    ),
    "12.2.8": ("rotavirus", ["ROTA", "VRH", "rotavírus", "diarreia", "gastroenterite"], ["crianca"]),
    "12.2.9": ("meningococica-c", ["MenC", "meningo C", "meningite C", "meningite", "doença meningocócica"], ["crianca"]),
    "12.2.10": (
        "meningococica-acwy",
        ["MenACWY", "meningo ACWY", "ACWY", "meningite", "doença meningocócica"],
        ["adolescente"],
    ),
    "12.2.11": ("febre-amarela", ["VFA", "FA", "febre amarela", "CIVP", "certificado internacional"], ["crianca", "adolescente", "adulto"]),
    "12.2.12": (
        "triplice-viral",
        ["SCR", "tríplice viral", "MMR", "sarampo", "caxumba", "rubéola"],
        ["crianca", "adolescente", "adulto"],
    ),
    "12.2.13": ("hepatite-a", ["HAinf", "HA", "hepatite A", "hep A"], ["crianca"]),
    "12.2.14": (
        "tetraviral",
        ["SCRV", "tetra viral", "MMRV", "sarampo", "caxumba", "rubéola", "varicela", "catapora"],
        ["crianca"],
    ),
    "12.2.15": ("dupla-adulto", ["dT", "dupla adulto", "difteria", "tétano", "antitetânica"], TODOS),
    "12.2.16": (
        "dtpa",
        ["dTpa", "tríplice bacteriana acelular", "dTpa adulto", "coqueluche", "pertussis", "difteria", "tétano",
         "gestante"],
        ["gestante", "adulto"],
    ),
    "12.2.17": ("hpv", ["HPV4", "HPV", "HPV quadrivalente", "papilomavírus", "câncer do colo do útero", "verrugas genitais"],
                ["adolescente", "adulto"]),
    "12.2.18": ("influenza", ["INF3", "influenza", "gripe", "vacina da gripe", "trivalente"],
                ["crianca", "adolescente", "adulto", "idoso"]),
    "12.2.19": ("raiva", ["VR", "raiva", "antirrábica", "mordedura", "profilaxia pós-exposição", "pré-exposição"], TODOS),
    "12.2.20": (
        "pneumococica-23",
        ["VPP23", "pneumo 23", "pneumocócica polissacarídica", "pneumonia", "pneumococo"],
        ["crianca", "adolescente", "adulto", "idoso"],
    ),
    "12.2.21": ("varicela", ["VZ", "VVZ", "varicela", "catapora"], ["crianca", "adolescente", "adulto"]),
}

# idadeMinima: (campo de origem, início exato da frase, fim exato da frase).
# Só vacinas cuja seção declara explicitamente a idade inicial da população indicada
# ("a partir de", "entre X e Y", "de X até Y", "Idade mínima"). As demais ficam consta:false.
IDADE_MINIMA: dict[str, tuple[str, str, str]] = {
    "12.2.3": ("esquema", "Idade mínima: em situações especiais", "componentes pertussis e HiB."),
    "12.2.4": ("indicacao", "Está recomendada para crianças de um até", "conforme Calendário Nacional de Vacinação."),
    "12.2.6": ("indicacao", "A vacinação é recomendada para crianças de 15", "conforme Calendário Nacional de Vacinação."),
    "12.2.8": ("esquema", "A primeira dose pode ser administrada a partir de", "3 meses e 15 dias de idade."),
    "12.2.10": ("indicacao", "A vacinação é recomendada para adolescentes", "entre 11 e 14 anos de idade."),
    "12.2.11": ("indicacao", "A população-alvo para vacinação", "conforme Calendário Nacional de Vacinação."),
    "12.2.12": ("indicacao", "Na rotina dos serviços, a vacinação é recomendada", "conforme Calendário Nacional de Vacinação."),
    "12.2.13": ("indicacao", "O PNI normatiza a vacinação de crianças", "conforme o Calendário Nacional de Vacinação."),
    "12.2.15": ("indicacao", "indicada para pessoas a partir de 7 anos", "a depender de situação vacinal anterior."),
    "12.2.17": ("indicacao", "O PNI normatiza a vacinação de adolescentes", "de 9 a 14 anos de idade."),
    "12.2.18": ("indicacao", "A vacinação anual é recomendada para grupos", "a partir de 6 meses de idade."),
}


def nome_e_sigla(titulo: str) -> tuple[str, str | None]:
    m = re.match(r"^(.*?)\s*[–—]\s*([^–—]+)$", titulo)
    if not m:
        return titulo.strip(), None
    return m.group(1).strip(), m.group(2).strip()


def sem_acento(s: str) -> str:
    import unicodedata

    return "".join(c for c in unicodedata.normalize("NFKD", s) if not unicodedata.combining(c))


def montar_campos(sec: Secao) -> tuple[dict, dict[str, list[tuple[str, int, int]]]]:
    """Agrupa os segmentos por campo → texto + citação (páginas onde o trecho está)."""
    por_campo: dict[str, list[tuple[str, int, int]]] = {}
    for seg in sec.segmentos:
        if seg.tipo != "texto" or seg.chave not in CAMPOS_FICHA:
            continue
        ja_tem = seg.chave in por_campo
        # 2º bloco do mesmo campo com subtítulo próprio: mantém o subtítulo do manual
        # para o leitor ver onde começa (ex.: "Contraindicações:" depois de "Outros tipos…")
        linhas = seg.linhas if (ja_tem and seg.rotulo and not seg.inclui_rotulo) else seg.conteudo
        por_campo.setdefault(seg.chave, []).extend(paragrafos(linhas))
    campos: dict = {}
    for campo in CAMPOS_FICHA:
        pars = [p for p in por_campo.get(campo, []) if p[0].strip()]
        if not pars:
            campos[campo] = {"consta": False}
            continue
        ini = min(p[1] for p in pars)
        fim = max(p[2] for p in pars)
        cit: dict = {"secao": sec.id, "pagina": ini}
        if fim != ini:
            cit["paginaFim"] = fim
        campos[campo] = {"consta": True, "texto": "\n".join(p[0] for p in pars), "citacao": cit}
    return campos, por_campo


def recortar_idade(sec: Secao, por_campo: dict[str, list[tuple[str, int, int]]]) -> dict:
    regra = IDADE_MINIMA.get(sec.id)
    if not regra:
        return {"consta": False}
    campo, inicio, fim = regra
    for texto, p_ini, p_fim in por_campo.get(campo, []):
        a = texto.find(inicio)
        if a < 0:
            continue
        b = texto.find(fim, a)
        if b < 0:
            break
        trecho = texto[a : b + len(fim)]
        if trecho.startswith("Idade mínima:"):
            trecho = trecho[len("Idade mínima:") :].strip()
        cit: dict = {"secao": sec.id, "pagina": p_ini}
        if p_fim != p_ini:
            cit["paginaFim"] = p_fim
        return {"consta": True, "texto": trecho, "citacao": cit}
    sys.exit(f"ERRO: âncora de idadeMinima não encontrada em {sec.id} ({campo}): {inicio!r} … {fim!r}")


def main() -> None:
    secoes, avisos = dividir_secoes()
    for a in avisos:
        print("AVISO:", a)
    fichas = []
    for sec in secoes:
        if not sec.eh_ficha:
            continue
        if sec.id not in VACINAS:
            sys.exit(f"ERRO: seção {sec.id} sem slug/apelidos curados em VACINAS")
        slug, apelidos, publicos = VACINAS[sec.id]
        nome, sigla = nome_e_sigla(sec.titulo)
        campos, por_campo = montar_campos(sec)
        campos["idadeMinima"] = recortar_idade(sec, por_campo)
        # apelidos: curados + sigla + variações sem acento (para busca tolerante)
        lista = ([sigla] if sigla else []) + apelidos
        lista += [sem_acento(a) for a in lista]
        vistos, apel = set(), []
        for a in lista:
            if a.lower() not in vistos:
                vistos.add(a.lower())
                apel.append(a)
        ficha = {
            "slug": slug,
            "nome": nome,
            **({"sigla": sigla} if sigla else {}),
            "apelidos": apel,
            "publicos": [p for p in TODOS if p in publicos],
            "secao": sec.id,
            "paginaIni": sec.pagina_ini,
            "paginaFim": sec.pagina_fim,
            "campos": {c: campos[c] for c in CAMPOS_FICHA},
            "documentoId": DOCUMENTO_ID,
            "versao": DOCUMENTO_VERSAO,
        }
        fichas.append(ficha)

    with open(SAIDA, "w", encoding="utf-8") as f:
        json.dump(fichas, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(f"{len(fichas)} fichas → {os.path.relpath(SAIDA, RAIZ)}")
    for fi in fichas:
        falta = [c for c in CAMPOS_FICHA if not fi["campos"][c]["consta"]]
        print(f"  {fi['secao']:8} {fi['slug']:20} p.{fi['paginaIni']}–{fi['paginaFim']}  consta:false → {', '.join(falta) or '—'}")


if __name__ == "__main__":
    main()

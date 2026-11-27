"""
Parser estrutural do manual (usado por chunks.py e fichas.py).

1. Lê o SUMÁRIO (PDF 12–16) para saber quais seções numeradas existem e em que
   página impressa começam. Isso evita confundir títulos com listas numeradas.
2. Percorre o corpo página a página (páginas com número impresso detectado),
   localiza cada título do sumário e atribui cada linha à sua seção.
3. Dentro de cada seção separa QUADROS/FIGURAS (do rótulo "Quadro N" até a
   linha "Fonte:" e notas de rodapé) do texto corrido.
4. Nas seções 12.2.1–12.2.21 (fichas das vacinas), divide o texto pelos
   subtítulos do manual ("Apresentação:", "Composição:", "Indicação:"…).
"""
from __future__ import annotations

import re
from dataclasses import dataclass, field

from comum import Linha, carregar_paginas, linhas_corpo, normalizar

# ---------------------------------------------------------------- sumário


@dataclass
class Entrada:
    id: str  # "12.2.12", "Apresentação", "Apêndice A"
    titulo: str  # título por extenso, como no sumário
    pagina: int  # página impressa indicada no sumário


@dataclass
class Segmento:
    """Pedaço contíguo de uma seção: texto corrido de um campo, ou um quadro/figura."""

    tipo: str  # "texto" | "quadro"
    chave: str | None = None  # campo da ficha ("indicacao"…), "administracao" ou None
    rotulo: str | None = None  # subtítulo do manual que abriu o segmento ("Indicação:")
    inclui_rotulo: bool = False  # o rótulo faz parte do conteúdo (ex.: "Uma dose:")
    quadro_id: str | None = None  # "Quadro 19", "Figura 22"
    linhas: list[Linha] = field(default_factory=list)  # linhas originais (com rótulo)
    conteudo: list[Linha] = field(default_factory=list)  # linhas sem o rótulo
    fechado: bool = False

    @property
    def paginas(self) -> tuple[int, int]:
        ps = [l.pagina for l in self.linhas if not l.quebra and l.s]
        return (min(ps), max(ps)) if ps else (0, 0)


@dataclass
class Secao:
    entrada: Entrada
    pagina_ini: int
    linhas: list[Linha] = field(default_factory=list)
    segmentos: list[Segmento] = field(default_factory=list)

    @property
    def id(self) -> str:
        return self.entrada.id

    @property
    def titulo(self) -> str:
        return self.entrada.titulo

    @property
    def pagina_fim(self) -> int:
        ps = [l.pagina for l in self.linhas if not l.quebra and l.s]
        return max(ps) if ps else self.pagina_ini

    @property
    def eh_ficha(self) -> bool:
        return bool(re.fullmatch(r"12\.2\.\d+", self.id))


ID_RE = re.compile(r"^(\d{1,2}(?:\.\d{1,2}){0,3})\s+(.+)$")
APENDICE_RE = re.compile(r"^(Apêndice [A-Z])\s+[–—-]\s+(.+)$")


def ler_sumario(paginas: list[dict]) -> list[Entrada]:
    """O sumário ocupa as páginas do PDF que começam em 'SUMÁRIO' até a página antes do corpo."""
    ini = next(i for i, p in enumerate(paginas) if p["texto"].lstrip().startswith("SUMÁRIO"))
    linhas: list[str] = []
    for p in paginas[ini:]:
        if not p["impressa_inferida"]:
            break
        linhas += [l.strip() for l in p["texto"].splitlines() if l.strip()]
    linhas = [l for l in linhas if l != "SUMÁRIO"]

    entradas: list[Entrada] = []
    pendente = ""
    for l in linhas:
        m = re.match(r"^(.*?)\s{2,}(\d{1,3})$", l) or re.match(r"^(.*\D)\s(\d{1,3})$", l)
        if not m:
            pendente = (pendente + " " + l).strip()
            continue
        texto = (pendente + " " + m.group(1)).strip()
        texto = re.sub(r"\s+", " ", texto)
        pendente = ""
        pag = int(m.group(2))
        mi = ID_RE.match(texto)
        ma = APENDICE_RE.match(texto)
        if mi:
            entradas.append(Entrada(mi.group(1), mi.group(2), pag))
        elif ma:
            entradas.append(Entrada(ma.group(1), ma.group(2), pag))
        else:
            entradas.append(Entrada(texto, texto, pag))
    return entradas


# ---------------------------------------------------------------- corpo


def linhas_do_corpo(paginas: list[dict]) -> list[Linha]:
    """Todas as linhas das páginas numeradas, em ordem, com marcador de fim de página."""
    saida: list[Linha] = []
    for p in paginas:
        if p["impressa_inferida"]:
            continue
        for t in linhas_corpo(p["texto"]):
            saida.append(Linha(p["impressa"], t))
        saida.append(Linha(p["impressa"], "", quebra=True))
    return saida


def _localizar_titulo(linhas: list[Linha], desde: int, e: Entrada) -> tuple[int, int] | None:
    """Acha a linha onde o título começa (perto da página do sumário). Retorna (início, fim exclusivo)."""
    pref = "" if e.id == e.titulo else normalizar(e.id)

    def norm(t: str) -> str:
        # ignora dígitos depois do número da seção (chamadas de nota: "soros1")
        n = normalizar(t)
        return n[: len(pref)] + re.sub(r"\d", "", n[len(pref) :]) if n.startswith(pref) else n

    alvo = norm(e.titulo if e.id == e.titulo else f"{e.id} {e.titulo}")
    minimo = min(len(alvo), len(pref) + 8)
    for i in range(desde, len(linhas)):
        ln = linhas[i]
        if ln.pagina > e.pagina + 2:
            return None
        if ln.pagina < e.pagina - 1 or ln.quebra or not ln.s:
            continue
        n = norm(ln.s)
        if len(n) >= minimo and alvo.startswith(n):
            # título pode continuar nas linhas seguintes (capítulos em caixa alta)
            acum, j = n, i + 1
            while acum != alvo and j < len(linhas):
                prox = linhas[j]
                if prox.quebra or not prox.s:
                    j += 1
                    if j - i > 8:
                        break
                    continue
                cand = acum + re.sub(r"\d", "", normalizar(prox.s))
                if alvo.startswith(cand):
                    acum, j = cand, j + 1
                else:
                    break
            return i, j
    return None


def dividir_secoes(paginas: list[dict] | None = None) -> tuple[list[Secao], list[str]]:
    paginas = paginas or carregar_paginas()
    entradas = ler_sumario(paginas)
    linhas = linhas_do_corpo(paginas)
    avisos: list[str] = []
    achados: list[tuple[int, int, Entrada]] = []
    pos = 0
    for e in entradas:
        r = _localizar_titulo(linhas, pos, e)
        if r is None:
            avisos.append(f"título do sumário não localizado no corpo: {e.id} {e.titulo} (p. {e.pagina})")
            continue
        achados.append((r[0], r[1], e))
        pos = r[1]
    secoes: list[Secao] = []
    for k, (ini, fim, e) in enumerate(achados):
        prox = achados[k + 1][0] if k + 1 < len(achados) else len(linhas)
        for sec in subdividir(Secao(e, linhas[ini].pagina, linhas[fim:prox])):
            sec.segmentos = segmentar(sec)
            secoes.append(sec)
    return secoes, avisos


def subdividir(sec: Secao) -> list[Secao]:
    """
    Subseções que não aparecem no sumário (ex.: 9.4.3.1, 10.1.4.4). Só aceita a
    numeração em sequência (id.1, id.2, …) para não confundir com listas.
    """
    if not re.fullmatch(r"\d+(\.\d+)+", sec.id):
        return [sec]
    partes: list[Secao] = [Secao(sec.entrada, sec.pagina_ini, [])]
    n = 1
    for ln in sec.linhas:
        m = re.match(rf"^\s*{re.escape(sec.id)}\.{n}\.?\s+([A-ZÀ-Ú0-9].*)$", ln.texto) if ln.s else None
        if m:
            titulo = re.sub(r"\s+", " ", m.group(1)).strip()
            partes.append(Secao(Entrada(f"{sec.id}.{n}", titulo, ln.pagina), ln.pagina, []))
            n += 1
            continue
        partes[-1].linhas.append(ln)
    return [p for p in partes if p is partes[0] or p.linhas] if n > 1 else [sec]


# ---------------------------------------------------------------- quadros e campos

QUADRO_RE = re.compile(r"^\s*(?:.*\S\s{8,})?((?:Quadro|Figura) \d+)\s*$")
FONTE_RE = re.compile(r"^Fonte:")

# Subtítulos do manual → campo da ficha. A ordem importa (primeiro que casar).
# inclui_rotulo=True quando o rótulo carrega informação ("Uma dose:").
ROTULOS: list[tuple[re.Pattern[str], str, bool]] = [
    (re.compile(r"^Apresentação:"), "apresentacao", False),
    (re.compile(r"^Composição:"), "composicao", False),
    (re.compile(r"^Indicação:"), "indicacao", False),
    (re.compile(r"^Contraindicaç(?:ão|ões):"), "contraindicacoes", False),
    (re.compile(r"^Precauç(?:ão|ões)(?: gerais)?:"), "precaucoes", False),
    (re.compile(r"^Esquema, dose e volume:"), "esquema", False),
    (re.compile(r"^Esquema vacinal e volume da dose:"), "esquema", False),
    (re.compile(r"^Uma dose:"), "esquema", True),
    (re.compile(r"^Conservação:"), "conservacao", False),
    (re.compile(r"^Simultaneidade de administração:"), "simultaneidade", False),
    (re.compile(r"^Vias? de [Aa]dministração:"), "via", False),
    (re.compile(r"^Procedimentos (?:específicos )?(?:no|para o|na) preparo\b[^:]*:"), "preparo", False),
    (re.compile(r"^Procedimentos (?:específicos )?após a administração\b[^:]*:"), "aposAdministracao", False),
    # não há campo na ficha para isto (ver relatório): fica só nos chunks
    (re.compile(r"^Procedimentos (?:específicos )?(?:para a|na) administração\b[^:]*:"), "administracao", False),
]

# Subtítulos sem dois-pontos (curadoria a partir do PDF). Encerram o campo corrente
# e abrem outro; o subtítulo entra no texto como 1º parágrafo, para dar contexto.
# None = trecho fica fora das fichas (só nos chunks).
SUBTITULOS: dict[str, str | None] = {
    # 12.2.2 hepatite B: subseção de revacinação de não respondedores
    "Revacinação": None,
    # 12.2.11 febre amarela: ambos dizem quando a vacina está contraindicada
    "Pessoas vivendo com HIV/síndrome da imunodeficiência adquirida (aids)": "contraindicacoes",
    "Outros tipos de imunossupressão": "contraindicacoes",
}

# Campos de procedimento que, quando dizem "não há orientação específica", terminam ali.
CAMPOS_PROCEDIMENTO = {"preparo", "administracao", "aposAdministracao"}


def _casar_rotulo(texto: str) -> tuple[str, bool, str] | None:
    for rx, chave, inclui in ROTULOS:
        m = rx.match(texto)
        if m:
            return chave, inclui, m.group(0)
    return None


def segmentar(sec: Secao) -> list[Segmento]:
    """Divide as linhas da seção em segmentos de texto (por campo, nas fichas) e quadros."""
    segs: list[Segmento] = []
    atual = Segmento("texto")
    segs.append(atual)
    linhas = sec.linhas
    i = 0

    def novo(seg: Segmento) -> Segmento:
        segs.append(seg)
        return seg

    while i < len(linhas):
        ln = linhas[i]
        s = ln.s

        # ---- quadro / figura: do rótulo até "Fonte:" + notas (até linha em branco/fim de página)
        mq = QUADRO_RE.match(ln.texto) if s else None
        if mq and not ln.quebra:
            anterior = atual
            q = novo(Segmento("quadro", quadro_id=mq.group(1)))
            j = i
            achou_fonte = False
            while j < len(linhas):
                lj = linhas[j]
                if j > i and not achou_fonte and lj.s and (
                    QUADRO_RE.match(lj.texto) or (sec.eh_ficha and _casar_rotulo(lj.s))
                ):
                    break  # segurança: quadro sem "Fonte:"
                if achou_fonte and (lj.quebra or not lj.s):
                    break
                q.linhas.append(lj)
                if FONTE_RE.match(lj.s):
                    achou_fonte = True
                j += 1
            q.conteudo = q.linhas
            # retoma o campo que estava aberto antes do quadro
            atual = novo(
                Segmento("texto", chave=anterior.chave, rotulo=None, fechado=anterior.fechado)
            )
            i = j
            continue

        if sec.eh_ficha and s and not ln.quebra:
            # rótulo que pode quebrar linha ("Procedimentos … pneumocócica\n10-valente (conjugada): …")
            texto_rotulo, extra = s, 0
            if s.startswith("Procedimentos") and ":" not in s:
                k = i + 1
                while k < len(linhas) and (linhas[k].quebra or not linhas[k].s):
                    k += 1
                if k < len(linhas):
                    texto_rotulo, extra = s + " " + linhas[k].s, k - i
            r = _casar_rotulo(texto_rotulo)
            if r:
                chave, inclui, rot = r
                atual = novo(Segmento("texto", chave=chave, rotulo=rot, inclui_rotulo=inclui))
                atual.linhas += linhas[i : i + extra + 1]
                if inclui:
                    atual.conteudo += linhas[i : i + extra + 1]
                else:
                    # resto da linha depois dos dois-pontos do rótulo
                    ult = linhas[i + extra]
                    pos = texto_rotulo.index(rot) + len(rot)
                    resto_total = texto_rotulo[pos:].strip()
                    if resto_total:
                        atual.conteudo.append(Linha(ult.pagina, resto_total))
                i += extra + 1
                _talvez_fechar(atual)
                continue
            if s in SUBTITULOS:
                atual = novo(Segmento("texto", chave=SUBTITULOS[s], rotulo=s, inclui_rotulo=True))
                atual.linhas += [ln, Linha(ln.pagina, "")]
                atual.conteudo += [ln, Linha(ln.pagina, "")]  # subtítulo = parágrafo próprio
                i += 1
                continue
            if atual.fechado:
                # texto depois de "não há orientações específicas." não pertence ao campo
                atual = novo(Segmento("texto", chave=None))

        atual.linhas.append(ln)
        atual.conteudo.append(ln)
        if sec.eh_ficha and s:
            _talvez_fechar(atual)
        i += 1

    return [g for g in segs if any(l.s for l in g.linhas)]


def _talvez_fechar(seg: Segmento) -> None:
    """Fecha campo de procedimento cujo 1º parágrafo diz que não há orientação específica."""
    if seg.chave not in CAMPOS_PROCEDIMENTO or seg.fechado:
        return
    texto = " ".join(l.s for l in seg.conteudo if l.s)
    em_branco = any(not l.s and not l.quebra for l in seg.conteudo)
    if not em_branco and re.search(r"não há", texto) and texto.endswith("."):
        seg.fechado = True


def ler_lista_quadros(paginas: list[dict]) -> dict[str, tuple[str, int]]:
    """Títulos de quadros e figuras das listas do início do manual: {"Quadro 21": (título, página)}."""
    saida: dict[str, tuple[str, int]] = {}
    linhas: list[str] = []
    for p in paginas:
        if not p["impressa_inferida"]:
            break
        t = p["texto"].lstrip()
        if t.startswith("LISTA DE QUADROS") or t.startswith("LISTA DE FIGURAS") or (
            linhas and re.match(r"^(Quadro|Figura) \d+", t)
        ):
            linhas += [l.strip() for l in p["texto"].splitlines() if l.strip()]
        elif linhas:
            break
    atual: list[str] = []
    for l in linhas:
        if l.startswith("LISTA DE"):
            continue
        if re.match(r"^(Quadro|Figura) \d+", l):
            atual = [l]
        elif atual:
            atual.append(l)
        else:
            continue
        m = re.match(r"^(.*?)\s+(\d{1,3})$", " ".join(atual))
        if m:
            texto = re.sub(r"\s+", " ", m.group(1))
            mi = re.match(r"^((?:Quadro|Figura) \d+)\s+(.*)$", texto)
            if mi:
                saida[mi.group(1)] = (mi.group(2), int(m.group(2)))
            atual = []
    return saida

# Pipeline de ingestão do manual (Frente A)

Transforma o *Manual de Normas e Procedimentos para Vacinação* (PDF, 296 p.) em:

- `data/fichas.json` — 21 fichas determinísticas (`FichaVacina[]`), seções 12.2.1–12.2.21;
- `data/chunks.json` — chunks do manual inteiro para o RAG (`ChunkManual[]`);
- tabela `chunks` no Supabase com embeddings (opcional, precisa de chaves).

Requisitos: Python 3.10+ (só biblioteca padrão) e `pdftotext`/`pdfinfo` do poppler
em `/opt/homebrew/bin` (`brew install poppler`). Node só para o upload.

O PDF não fica no git. O script procura, nesta ordem: argumento da linha de comando,
`$MANUAL_PDF_PATH`, `./manual-de-normas-e-procedimentos-para-vacinacao.pdf` e a raiz
do projeto principal (quando rodando num worktree em `.claude/worktrees/<nome>`).

## Ordem

```bash
# 1. texto por página + página impressa (rodapé) → data/ingest/paginas.json
python3 scripts/ingest/extrair_paginas.py [caminho/do/manual.pdf]

# 2. fichas das 21 vacinas → data/fichas.json
python3 scripts/ingest/fichas.py

# 3. chunks do manual → data/chunks.json
python3 scripts/ingest/chunks.py

# 4. verificação de fidelidade (precisa passar antes de commitar)
python3 scripts/ingest/verificar.py

# 5. embeddings + upsert no Supabase (só local; usa a service_role)
npx tsx --env-file=.env.local scripts/ingest/upload.ts            # upsert por id
npx tsx --env-file=.env.local scripts/ingest/upload.ts --substituir  # apaga o documento antes
```

As etapas 2 e 3 só leem `data/ingest/paginas.json`; rodar a 1 de novo só é preciso se o PDF mudar.

## Arquivos

| Arquivo | Papel |
|---|---|
| `comum.py` | caminhos, limpeza de cabeçalho/rodapé, junção de linhas (hifenização), normalização para comparação |
| `parser_manual.py` | lê o sumário, localiza os títulos no corpo, separa quadros/figuras e divide as fichas por subtítulo |
| `extrair_paginas.py` | `pdftotext -layout` página a página; detecta o número impresso (impressa = PDF − 1 no corpo; páginas sem número são interpoladas e marcadas `impressa_inferida`) |
| `fichas.py` | monta as fichas; curadoria de slug/apelidos/públicos e da frase de idade mínima |
| `chunks.py` | chunks de ~500–800 tokens, sobreposição ~80, sem cruzar seção (nem subtítulo, nas fichas) |
| `verificar.py` | confere toda citação das fichas e as páginas dos chunks contra o texto do PDF |
| `upload.ts` | embeddings `gemini-embedding-001` (768, `RETRIEVAL_DOCUMENT`) + upsert na tabela `chunks` |

## Regras de fidelidade

- Texto de ficha = trecho literal do manual. Limpeza permitida: espaços, quebras de linha,
  hifenização de fim de linha, glifo de marcador (→ `•`) e "o" sobrescrito de graus (`+2oC` → `+2°C`).
  Erros de digitação do próprio manual são mantidos (ex.: "trílice", "Condorme").
- O rótulo do manual ("Indicação:") não entra no texto da ficha; entra nos chunks.
- Campo sem subtítulo correspondente na seção = `{ "consta": false }`.
- `idadeMinima` só é preenchida quando a seção declara explicitamente a idade inicial
  ("a partir de", "entre X e Y", "de X até Y", "Idade mínima"); a frase é recortada do
  texto extraído e verificada. Tabela `IDADE_MINIMA` em `fichas.py`.
- Quadros não entram no texto das fichas (o layout de tabela não sobrevive à extração);
  viram chunks próprios (`secao_id: "Quadro 19"`).

## Mapeamento dos subtítulos do manual → campo

| Manual | Campo |
|---|---|
| Apresentação: | `apresentacao` |
| Composição: | `composicao` |
| Indicação: | `indicacao` |
| Contraindicação: / Contraindicações: | `contraindicacoes` |
| Precauções: / Precauções gerais: | `precaucoes` |
| Esquema, dose e volume: / Esquema vacinal e volume da dose: / Uma dose: | `esquema` |
| Conservação: | `conservacao` |
| Simultaneidade de administração: | `simultaneidade` |
| Via(s) de administração: | `via` |
| Procedimentos específicos no/para o preparo… | `preparo` |
| Procedimentos específicos após a administração… | `aposAdministracao` |
| Procedimentos (específicos) para a/na administração… | sem campo na ficha (só chunk) |

Subtítulos sem dois-pontos tratados à parte (`SUBTITULOS` em `parser_manual.py`):
"Revacinação" (12.2.2) fica só nos chunks; "Pessoas vivendo com HIV/…" e
"Outros tipos de imunossupressão" (12.2.11) entram em `contraindicacoes`.

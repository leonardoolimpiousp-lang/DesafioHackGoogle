# Frentes paralelas do MVP

Base: `docs/PRD-VacinAI.html` (plano) e `knowledge/product/design-system.md`. A F0 fixou os contratos; cada frente trabalha num branch próprio e só toca os arquivos dela. Merge na ordem: ingestão → RAG → profissional → paciente.

## Contratos fixos (F0) — não editar sem combinar
- `lib/types.ts` — tipos de domínio (FichaVacina, ChunkManual, RespostaRAG, TelaPaciente…)
- `lib/contracts.ts` — contratos de `/api/perguntar` (NDJSON), `/api/paciente`, `/api/feedback`
- `lib/handoff.ts` — passagem Profissional → Paciente
- `lib/fichas.ts` — leitura de `data/fichas.json`
- `supabase/migrations/0001_init.sql` — tabelas `chunks` e `feedback`
- `app/layout.tsx`, `app/globals.css` — shell e tokens
- `package.json` — dependências. Frentes não instalam pacotes; se precisar, registrar no relatório.

## Donos dos arquivos
| Frente | Branch | Pode criar/editar |
|---|---|---|
| A · Ingestão | `frente/ingestao` | `scripts/ingest/**`, `data/fichas.json`, `data/chunks.json`, `data/ingest/**` |
| B · RAG | `frente/rag` | `lib/rag/**`, `app/api/**`, `supabase/migrations/0002_*.sql` em diante, `eval/**` |
| C · Profissional | `frente/profissional` | `app/page.tsx`, `app/vacinas/**`, `app/perguntar/**`, `components/profissional/**`, `components/ui/{VaccineSearch,CitationChip,VaccineSheet,AiAnswer,NotInManual}.tsx` (+ `.module.css`), `lib/busca.ts` (+ teste) |
| D · Paciente | `frente/paciente` | `app/paciente/**`, `components/paciente/**`, `components/ui/{PatientView,LanguageLevel,AlarmCard,DoseStamp}.tsx` (+ `.module.css`), `lib/paciente/**` |

## Modo mock
`VACINAI_MOCK=1` (ou sem `GEMINI_API_KEY`): `/api/perguntar` responde de forma extrativa a partir de busca lexical em `data/chunks.json`; `/api/paciente` faz transformação determinística sem IA. Permite desenvolver as UIs sem chaves.

## Depois (não iniciado)
- F3.5 auditoria de acessibilidade, F4 avaliação de fidelidade e demo
- F5 carteira simulada (FHIR), P1-3 PWA/offline

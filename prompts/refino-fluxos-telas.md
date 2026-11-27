# Prompt — Refino de Fluxos e Telas com Base no Uso Real

> Quando usar: fase **F4** do PRD, depois da auditoria (F3.5) e dos primeiros testes com o time de enfermagem; de novo após o piloto em UBS.

Projeto: VacinAI — assistente com RAG sobre o Manual de Normas e Procedimentos para Vacinação (MS, 2024) para enfermeiros e ACS, com Modo Paciente
Evidências disponíveis: `docs/auditoria-ux.md` (saída de `prompts/auditoria-usabilidade-acessibilidade.md`), `docs/feedback-testes.md` (notas dos testes com usuários) e os registros de "Útil / Não útil" das respostas no Supabase (P1-2 do PRD)
Ambiente / comando local: `npm run dev` → `http://localhost:3000`

Os primeiros usuários mostraram onde o produto gera atrito. Agora vamos refinar **fluxos e telas** a partir desse uso real — não do fluxo idealizado no papel, mas do que as pessoas de fato fizeram.

## Antes de refinar: junte a evidência

1. Leia, se existirem, a síntese de feedback e a auditoria de UX/acessibilidade (`docs/auditoria-ux.md`, `docs/feedback-testes.md` e o resumo dos feedbacks "Não útil").
2. Me pergunte qual **fluxo** vamos refinar primeiro — comece pelo de maior atrito no caminho crítico (**padrão: "pergunta ou ficha → Mostrar ao paciente → voltar ao profissional", que é onde a enfermeira troca de contexto na frente do paciente; alternativa: "buscar vacina → achar o campo certo na ficha"**), onde os usuários mais hesitam, voltam ou abandonam.

## Como conduzir

1. **Mapeie o fluxo atual** tal como o usuário percorre (não o ideal): cada passo até o objetivo e onde ocorre hesitação, retorno ou desistência.
2. **Ataque o maior atrito primeiro.** Remover um passo desnecessário vale mais que vários ajustes cosméticos. Reduza cliques e decisões no caminho crítico.
3. **Proponha a mudança com referência concreta**, não com adjetivos vagos. Se já existe uma tela ou padrão que funciona bem no produto (**a Ficha da vacina — `components/ui/VaccineSheet` — com chips de citação, e o Selo de dose — `components/ui/DoseStamp`**), use-o como base. Mantenha consistência com `knowledge/product/design-system.md`.
4. **Corrija cirurgicamente e evite "AI slop".** Não refaça a tela inteira sem necessidade nem quebre o que já funciona: aponte a seção ou o componente exato e o problema específico. Evite visual genérico (excesso de sombras/badges, tipografia espremida, baixo contraste).
5. **Do design ao código com disciplina.** Se houver mudança de fluxo ou código, oriente commit prévio, alteração em fatia pequena, verificação em `npm run dev` → `http://localhost:3000` e checagem de regressão nas áreas adjacentes (no VacinAI: chips de citação continuam abrindo o trecho, recusa "não consta no manual" continua sem números, Modo Paciente continua sem fatos novos).

## Regra de dados e acessibilidade

- **Regra D003:** trabalhe apenas com dados **fictícios**; nenhum dado identificável de paciente/usuário em exemplos ou prints.
- **Preservação de acessibilidade:** ao alterar fluxos ou componentes, contraste, alvos de toque, rótulos acessíveis e sinalização além da cor não podem regredir. Rode `python3 scripts/check-contrast.py` se mexer em cores e repita o teste só com teclado no fluxo alterado.

## Formato de saída

- `## Fluxo atual` (passos reais, pontos de atrito)
- `## Mudanças propostas` (por atrito, com referência concreta)
- `## Como testar` (o que deve funcionar após a mudança no ambiente local)

Refino consiste em remover o que atrapalha, não em adicionar enfeite. Se uma mudança não reduz atrito nem risco, provavelmente não é prioridade agora.

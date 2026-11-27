# Prompt — Auditoria de Usabilidade e Acessibilidade

> Quando usar: fase **F3.5** do PRD (antes da demo) e a cada mudança grande de tela. Saída esperada em `docs/auditoria-ux.md`, que alimenta `prompts/refino-fluxos-telas.md`.

Projeto: VacinAI — assistente com RAG sobre o Manual de Normas e Procedimentos para Vacinação (MS, 2024) para enfermeiros e ACS, com Modo Paciente para mostrar a tela ao paciente
Domínio / Contexto: saúde (Atenção Primária, sala de vacina e visita domiciliar)
Arquivo de design system (opcional): `knowledge/product/design-system.md`

O produto funciona — mas funciona **para todo mundo**, sob estresse, com pouca visão, com pressa? Quando o contexto é crítico (como saúde), usabilidade e acessibilidade não são acabamento: são **segurança**. Vamos auditar as telas contra um checklist consolidado.

## Antes de auditar: me alinhe

1. Leia `knowledge/product/design-system.md` se existir.
2. Aponte quais telas vamos revisar (comece pelo caminho crítico: **buscar vacina → ficha da vacina com chips de citação → pergunta livre e resposta com citação (incluindo o aviso "não consta no manual") → "Mostrar ao paciente" (seletor de nível, pictogramas, "Ouvir", cartão de sinais de alarme) → voltar ao profissional**; depois, se existir, a carteira simulada).
3. Me pergunte o contexto de uso real, partindo destes dados já levantados: quem usa (**enfermeiros da sala de vacina e agentes comunitários de saúde; do outro lado da tela, pacientes e cuidadores, muitos idosos, com baixa visão ou baixo letramento**), em que ambiente (**sala de vacina com fila e luz forte, e visita domiciliar com celular Android simples, 4G instável, às vezes ao sol, uma mão ocupada**), sob que pressão (**alta: fila contínua, poucos minutos por atendimento, risco clínico se uma dose, idade, intervalo ou contraindicação for lida errado**).

Antes do checklist, faça um retrato honesto do estado atual: **como está o look-and-feel** (é coerente com o design system ou tem a "cara de IA" genérica?) e **qual é o fluxo de telas e os cliques mais comuns** — o caminho que o usuário percorre de verdade para as 2 ou 3 tarefas principais. É esse caminho quente que a auditoria precisa proteger primeiro.

## Heurísticas de usabilidade (reveja cada tela contra elas)

- **Estado do sistema visível:** a tela sempre diz o que está acontecendo ("salvando…", "confirmado"). A dúvida "registrei ou não esse dado?" nunca pode existir.
- **Fale a língua do usuário**, não o jargão técnico nem o nome de coluna/tabela do banco.
- **Controle e liberdade:** saída clara (cancelar/voltar) e desfazer quando possível.
- **Consistência e padrões:** o mesmo elemento se comporta igual; link parece link, botão parece botão.
- **Reconhecer em vez de lembrar:** traga o contexto, não faça a pessoa decorar dados entre telas.
- **Minimalismo:** tire o que não serve; ruído visual esconde o dado que importa.
- **Prevenção de erro (crítica em fluxos sensíveis/saúde):** confirmação para ações críticas/irreversíveis (sem abusar — confirmação para tudo vira ruído), restrições que impedem o erro na origem, bons *defaults*, formatos tolerantes. Cuidado com a **fadiga de alerta**: se tudo é vermelho urgente, o cérebro ignora tudo.
- **Três estados de toda tela:** além do estado feliz, revise o **vazio** (primeira vez, sem dados) e o **erro** (mensagem humana: o que houve e como resolver).

Específico do VacinAI: confira se **toda informação técnica tem chip de citação (seção + página)**, se a recusa "não consta no manual" **nunca traz número de dose, idade ou intervalo**, e se o Modo Paciente **não acrescenta fatos** em relação à resposta do profissional.

## Acessibilidade (WCAG essencial) — alcance e conformidade

- **Contraste suficiente** texto/fundo (o "clarinho elegante" some sob luz forte ou na baixa visão).
- **Texto redimensionável** e **alvos de toque grandes** (mãos trêmulas, idosos, uso apressado).
- **Navegação por teclado** e **rótulos de verdade** (não só *placeholder*) + *alt* descritivo em imagens, para leitor de tela.
- **Cor nunca como único sinal** (combine com ícone, texto ou forma — daltonismo e baixa visão).
- Considere o **efeito meio-fio**: o que ajuda quem tem uma barreira melhora a experiência de todos.

### Níveis A, AA e AAA (régua da WCAG)

- **A** — mínimo absoluto; sem ele a tela é inutilizável para alguns grupos.
- **AA** — **alvo prático** e mais cobrado (leis, lojas de app, contratos). Ex.: contraste de texto maior ou igual a 4,5:1 (3:1 para texto grande), foco de teclado visível, rótulos e mensagens de erro programáticos. **Trabalhe para AA em tudo.**
- **AAA** — ideal, nem sempre alcançável em toda tela (ex.: contraste maior ou igual a 7:1). Persiga onde o risco é maior (fluxos críticos, público mais fragilizado), sem travar o produto. **No VacinAI: AAA obrigatório no Modo Paciente e nos sinais de alarme** (ver design system).

Indique, para cada achado, **qual nível (A / AA / AAA)** ele afeta para priorizar o obrigatório versus desejável.

### Como checar de verdade

- Considere resultados/indícios de **verificador automático** como **WAVE** (`wave.webaim.org`) e o **Lighthouse > Accessibility** do Chrome: contraste, rótulos ausentes, ordem de cabeçalhos e erros de ARIA (automático pega ~30%; o restante exige inspeção manual). Rode também `python3 scripts/check-contrast.py` se algum token de cor mudou.
- Avalie o **teste manual**: navegação **só com teclado** (Tab/Enter/Esc), ampliação de fonte para 200%, e uso de **leitor de tela** (VoiceOver no iOS/Mac, TalkBack no Android, NVDA no Windows) no fluxo crítico.

## Revisão de acessibilidade para lojas (Apple / Android)

Se o produto for app nativo, *wrapper* ou PWA distribuído na App Store / Google Play (o VacinAI começa como web/PWA; avalie como se fosse para a loja):

- **Leitor de tela nativo:** todo elemento interativo precisa de rótulo acessível para **VoiceOver** (iOS) e **TalkBack** (Android).
- **Alvos de toque:** mínimo confortável (~44×44pt no iOS, ~48×48dp no Android); nada colado.
- **Tipografia dinâmica:** respeite **Dynamic Type** (iOS) / **font scale** (Android) sem quebrar o layout.
- **Contraste e movimento:** honre "reduzir movimento" e não dependa só de cor.

Aponte explicitamente o que reprovaria em uma revisão de loja ou de qualidade.

## Letramento e clareza de comunicação

Considere que parte do público pode ter baixo letramento técnico ou de saúde (**profissionais: letramento técnico alto, mas ACS com formação de ensino médio; pacientes: baixo letramento em saúde frequente, idosos, cuidadores, pessoas que leem com dificuldade ou não leem — por isso o Modo Paciente tem nível "Bem simples" com frases de até 15 palavras, pictogramas e leitura em voz alta**). Escreva em **linguagem simples** (explique termos técnicos na primeira ocorrência), com **instruções acionáveis** e **baixa carga cognitiva sob estresse**.

## Regra de privacidade e dados

- **Regra D003:** audite apenas sobre dados **fictícios**; proibido incluir dados pessoais ou identificáveis de pacientes/usuários em exemplos ou capturas (nada de nome real, CPF, CNS ou data de nascimento real; a carteira simulada usa só pacientes de teste).

## Formato de saída

- `## Look-and-feel e fluxo` (retrato atual + caminho crítico de cliques)
- `## Achados por tela` (heurística ferida → problema → correção sugerida)
- `## Acessibilidade` (contraste, teclado, alvos, rótulos, cor — com nível A/AA/AAA e pontos de verificador automático / teste manual)
- `## Revisão de loja (Apple/Android)` (VoiceOver/TalkBack, alvos de toque, Dynamic Type, movimento)
- `## Letramento` (termos a traduzir, instruções a reescrever)
- `## Prioridade` (o que fere segurança/risco e o que é obrigatório A/AA primeiro)

Aponte problemas concretos e a correção correspondente, sem avaliações genéricas.

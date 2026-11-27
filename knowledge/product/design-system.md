# Design system do VacinAI

Fonte da verdade para Claude e Codex ao construir as telas. Preview visual: `docs/design-system.html`.
Se algo aqui conflitar com um pedido explícito do time, vale o pedido; registre a mudança neste arquivo.

## 1. Direção

**Conceito: "caderneta de vacinação".** O objeto de referência é a caderneta que o paciente leva à UBS: grade de doses, carimbo de dose aplicada, data e lote escritos à mão, e o manual técnico ao lado. Duas marcas visuais saem desse mundo e só delas:

1. **Chip de citação** `§ 12.2.12 · p. 204` — toda informação técnica mostra de onde veio, como uma nota de rodapé do manual.
2. **Selo de dose** — quadrado com borda dupla, como o campo carimbado da caderneta: aplicada, pendente, atrasada ou não indicada.

Tudo em volta fica quieto: fundo frio e limpo, tipografia muito legível, pouca cor. A ousadia está no selo de dose e no Modo Paciente em letra grande. Nada mais compete com eles.

**Serviço público de saúde, sem se passar pelo governo.** Seguimos os princípios do Padrão Digital de Governo (clareza, contraste, linguagem simples), mas **não usamos** logo, nome, cores oficiais nem a marca do SUS, do Ministério da Saúde ou do gov.br. O VacinAI é um projeto de hackathon, e a tela sempre diz isso no rodapé.

### Anti "AI slop": proibido

- Gradiente roxo/azul, glassmorphism, blur decorativo, "glow".
- Sombra cinza igual em todo card; o mesmo `border-radius` em tudo.
- Emoji como ícone ou marcador de seção.
- Fundo creme com serifa e acento terracota; fundo quase preto com um acento neon.
- Rótulo em CAIXA ALTA espaçada acima de cada título; "→" no fim de botões e links.
- Números grandes com rótulo pequeno (hero de métricas) sem motivo.
- Uma palavra do título em outra cor ou itálico.
- Animação de entrada em cada seção; hover que pula em todo card.
- Ilustração genérica de "médico sorrindo" ou imagem gerada por IA no Modo Paciente.
- Texto cinza-claro "elegante" sobre branco.

## 2. Tokens

### 2.1 Cor

Todas as combinações de texto abaixo foram medidas (script `scripts/check-contrast.py`). Meta: AA em tudo; AAA (7:1) no Modo Paciente e em sinais de alarme.

| Token | Claro | Escuro | Uso |
|---|---|---|---|
| `--bg` | `#F6F8F9` | `#0D1820` | Fundo da página (frio, levemente azulado) |
| `--surface` | `#FFFFFF` | `#13222C` | Folhas e painéis |
| `--ink` | `#102A3A` | `#E6EEF2` | Texto principal (13,9:1 / 15,3:1) |
| `--ink-soft` | `#3D5566` | `#A9BCC8` | Texto secundário (7,3:1 / 9,2:1) |
| `--line` | `#D5DEE4` | `#2A3D4A` | Divisórias (não é borda de controle) |
| `--line-strong` | `#7A8E9B` | `#6F8796` | Borda de campos e controles (≥ 3:1) |
| `--blue` | `#0A5BA8` | `#7DB8F0` | "Azul-sala": ação primária, links, foco |
| `--blue-tint` | `#E3EEF8` | `#15324A` | Fundo do chip de citação, seleção |
| `--green` | `#1D6E45` | `#7FD3A3` | Dose aplicada, sucesso |
| `--green-tint` | `#E2F2E8` | `#123326` | Fundo de sucesso |
| `--amber` | `#7A4F00` | `#F2C14E` | Atenção, dose atrasada, "não consta no manual" |
| `--amber-tint` | `#FFF1CC` | `#3A2C08` | Fundo de atenção |
| `--red` | `#A61B1B` | `#FF9A90` | Sinal de alarme, contraindicação (7,5:1 / 8,0:1) |
| `--red-tint` | `#FCE6E4` | `#3D1715` | Fundo de alarme (texto sobre ele usa `--ink`) |
| `--patient-bg` | `#FFFFFF` | `#0B1720` | Fundo do Modo Paciente |
| `--patient-ink` | `#0B1F2B` | `#F2F7FA` | Texto do Modo Paciente (16,9:1) |

Regras:
- Cor semântica (verde, âmbar, vermelho) **nunca** sozinha: sempre com ícone e texto.
- Azul é o único acento. Não criar novas cores sem passar pelo script.
- Tema escuro é desenhado, não invertido. Respeitar `prefers-color-scheme` e o atributo `data-theme`.

### 2.2 Tipografia

- **Atkinson Hyperlegible Next** (Google Fonts) para tudo. Foi desenhada pelo Braille Institute para leitores com baixa visão: letras como `I l 1` e `O 0` são inconfundíveis — essencial para doses, idades e lotes.
- **Atkinson Hyperlegible Mono** só para dados que precisam ser conferidos caractere a caractere: chip de citação, lote, data na caderneta.
- Fallback: `system-ui, -apple-system, "Segoe UI", Roboto, sans-serif`.
- Unidades em `rem`; suportar zoom de 200% sem rolagem horizontal.

| Token | Modo Profissional | Modo Paciente | Uso |
|---|---|---|---|
| `--text-xs` | 0.8125rem (13px) | — | Só chip de citação e lote |
| `--text-sm` | 0.9375rem (15px) | 1.125rem (18px) | Legendas |
| `--text-base` | 1.0625rem (17px) | 1.375rem (22px) | Corpo |
| `--text-lg` | 1.25rem (20px) | 1.625rem (26px) | Subtítulo |
| `--text-xl` | 1.625rem (26px) | 2rem (32px) | Título da tela |
| `--text-2xl` | 2.125rem (34px) | 2.5rem (40px) | Nome da vacina na ficha |

- Altura de linha: 1.55 no corpo, 1.2 em títulos. Linhas com até 68 caracteres.
- Pesos: 400 corpo, 600 rótulos e botões, 800 títulos. Nada de 300 (some em tela com brilho alto).
- Rótulos em caixa normal (sentence case). Números com `font-variant-numeric: tabular-nums`.

### 2.3 Espaço, forma, elevação, movimento

- Espaço em base 4: `4, 8, 12, 16, 24, 32, 48, 64` (`--space-1` a `--space-8`).
- Raio por papel, não um raio universal: controles `6px`; folhas e painéis `10px`; chip `4px`; selo de dose `2px` (é um carimbo, quase reto).
- Elevação: só a folha "Mostrar ao paciente" e menus usam sombra (`0 8px 24px rgba(16,42,58,.18)`). O resto separa por borda ou fundo.
- Alvo de toque mínimo **48×48 px**, com 8 px entre alvos.
- Foco: `outline: 3px solid var(--blue); outline-offset: 2px` em todo elemento focável, via `:focus-visible`.
- Movimento: 150 ms `ease-out` só para mudança de estado provocada pelo usuário (abrir folha, expandir). Com `prefers-reduced-motion: reduce`, zero animação.

## 3. Componentes

Cada componente lista estados e acessibilidade. Estados obrigatórios em toda tela: **carregando, vazio, erro, sucesso**.

### 3.1 Busca de vacina
- Campo grande com `<label>` visível "Buscar vacina" (placeholder não substitui o rótulo). Exemplo de dica abaixo: "Nome, sigla ou doença. Ex.: tríplice viral, SCR, sarampo".
- Sugestões em `role="listbox"` com setas, Enter e Esc; tolera acento e erro de digitação.
- Vazio: lista das 21 vacinas agrupadas por público (criança, adolescente, adulto, gestante, idoso).
- Sem resultado: "Não encontramos 'xyz' no manual. Confira a grafia ou procure pela doença."

### 3.2 Chip de citação
- Texto: `§ 12.2.12 · p. 204` (seção e página impressa). Fonte Mono, `--text-xs`, fundo `--blue-tint`, texto `--blue`.
- É um `<button>` que abre o trecho original numa folha lateral. Nome acessível: "Fonte: seção 12.2.12, página 204 do manual. Abrir trecho".
- Área de toque de 48 px garantida por padding invisível, mesmo com o chip visualmente pequeno.

### 3.3 Ficha da vacina
- Cabeçalho: nome por extenso (`--text-2xl`), sigla e chip de citação da seção.
- Campos na ordem: Indicação e idade mínima · Esquema, dose e volume · Contraindicações · Precauções · Via de administração · Conservação · Preparo · Simultaneidade · Após a administração · Apresentação e composição.
- Cada campo é um `<section>` com `<h3>`; contraindicações levam ícone de alerta e borda esquerda `--red`.
- Campo ausente: bloco âmbar "Não consta no manual" — nunca vazio, nunca preenchido por IA.
- Botão fixo no rodapé: "Mostrar ao paciente".

### 3.4 Resposta da IA (pergunta livre)
- Começa pela resposta direta em uma frase em negrito; depois o detalhe; chips de citação ao fim de cada afirmação.
- Região com `aria-live="polite"`; durante o streaming mostrar "Consultando o manual…" (texto, não só spinner).
- Erro de rede: "Sem conexão. As fichas continuam disponíveis; perguntas livres precisam de internet." + botão "Tentar de novo".

### 3.5 Aviso "não consta no manual"
- Fundo `--amber-tint`, ícone de livro com interrogação, título "O manual não traz essa informação".
- Texto: o que procurar e onde (Calendário Nacional, notas técnicas do PNI, coordenação de imunização).
- Nunca mostra número de dose, idade ou intervalo.

### 3.6 Seletor de nível de linguagem
- Grupo de três botões de alternância (`role="radiogroup"`): "Bem simples", "Simples", "Completo". Padrão: "Simples".
- Mudar o nível mantém a rolagem e anuncia "Texto em linguagem bem simples".

### 3.7 Folha "Mostrar ao paciente"
- Ocupa a tela inteira, fundo `--patient-bg`, tipografia da coluna Modo Paciente.
- Topo: botão "Voltar para o profissional" (48 px, Esc fecha) e botão "Ouvir" / "Pausar".
- Conteúdo em blocos curtos: pictograma (64 px) + frase. Uma ideia por bloco.
- Rodapé discreto: "Fonte: Manual do Ministério da Saúde, p. X" e "VacinAI — projeto de hackathon".
- Gestão de foco: ao abrir, foco no título; ao fechar, volta ao botão que abriu.

### 3.8 Cartão de sinais de alarme
- Três blocos fixos: "Pode acontecer e é normal" (neutro), "Procure a UBS ou um serviço de saúde se…" (`--red-tint`, ícone de alerta, borda `--red` 4 px), "Sua próxima dose" (selo de dose + data).
- Data da próxima dose vem do profissional ou da carteira, nunca da IA.

### 3.9 Selo de dose (marca do produto)
- Quadrado de 56 px, borda dupla de 2 px, raio 2 px, data em Mono e rótulo da dose ("D1", "D2", "Reforço").
- Estados, sempre com ícone + texto:
  - **Aplicada**: borda `--green`, ícone de visto, data e lote.
  - **Pendente**: borda tracejada `--line-strong`, texto "a partir de 15/03/2027".
  - **Atrasada**: borda `--amber`, ícone de relógio, "atrasada desde…".
  - **Não indicada**: cinza, ícone de traço, "não se aplica nesta idade".
- Nome acessível: "Tríplice viral, dose 1, aplicada em 12/02/2026".

### 3.10 Linha do tempo da carteira (mock)
- Linhas por vacina, colunas por dose, selos de dose nas células. Em celular, vira lista por vacina.
- Faixa fixa no topo: "Paciente de teste — dados fictícios" (regra D003).

### 3.11 Botões
- Primário: fundo `--blue`, texto branco no claro (6,8:1) e texto `--surface` no escuro (7,7:1), 48 px de altura, raio 6 px.
- Secundário: borda `--line-strong`, texto `--ink`.
- Texto do botão diz a ação: "Mostrar ao paciente", "Ouvir", "Tentar de novo". Nunca "Enviar" ou "OK" sozinho.
- Desabilitado só quando necessário, e com explicação ao lado.

## 4. Pictogramas do Modo Paciente

Biblioteca fechada, traço de 2,5 px, cantos arredondados, em `currentColor`, desenhada pelo time (SVG inline). A IA só escolhe da lista; nunca gera imagem.

| id | Mostra | Texto alternativo |
|---|---|---|
| `local-braco` | braço com ponto no ombro | "Vacina no braço" |
| `local-coxa` | coxa de bebê com ponto | "Vacina na coxa" |
| `gota-oral` | gotas na boca | "Vacina em gotas, pela boca" |
| `febre` | termômetro | "Febre" |
| `dor-local` | braço com linhas de dor | "Dor no local da vacina" |
| `inchaco` | círculo vermelho na pele | "Vermelhidão ou inchaço no local" |
| `alarme` | triângulo com exclamação | "Sinal de alarme" |
| `falta-ar` | pulmões com seta | "Falta de ar" |
| `desmaio` | pessoa deitada | "Tontura ou desmaio" |
| `retorno` | casa da UBS com seta | "Volte à unidade de saúde" |
| `calendario` | calendário com dia marcado | "Data da próxima dose" |
| `gestante` | silhueta gestante | "Gestante" |
| `alergia` | mão com pontos | "Alergia" |
| `aguardar` | relógio de 15 min | "Espere 15 minutos na unidade" |

Pictograma informativo leva `alt`/`aria-label`; quando a frase ao lado já diz o mesmo, usa `alt=""` (decorativo), seguindo a árvore de decisão de alt do W3C.

## 5. Conteúdo e voz

- **Profissional:** técnico e direto, como uma colega experiente. Termos do manual sem simplificar.
- **Paciente:** frases de até 15 palavras ("Bem simples"), verbos no imperativo gentil ("Volte se…"), sem siglas, sem jargão; termo técnico só com explicação na primeira vez.
- Erros dizem o que houve e o que fazer, sem pedir desculpas.
- Números: "30 dias", "0,5 mL", "+2 °C a +8 °C" (vírgula decimal, espaço antes da unidade).
- Dados: apenas fictícios em exemplos, prints e testes (regra D003).

## 6. Acessibilidade (obrigatório)

WCAG 2.2 AA em tudo, alinhada à ABNT NBR 17225 e à diretriz do guia do hack:
- HTML semântico (`header`, `nav`, `main`, `button`, `a href`, `label`), títulos em ordem `h1`→`h3`.
- 100% operável por teclado (Tab, Shift+Tab, Enter, Espaço, Esc), foco visível, sem `tabindex` positivo.
- Contraste ≥ 4,5:1 em texto, ≥ 3:1 em controles e ícones informativos; AAA no Modo Paciente.
- Alvos ≥ 48×48 px; zoom de 200% sem rolagem horizontal.
- `aria-live="polite"` para respostas e erros; cor nunca como único sinal; `prefers-reduced-motion`.
- Leitura em voz alta (Web Speech API, `pt-BR`) no Modo Paciente.
- Verificação: Lighthouse ≥ 95, WAVE sem erros, teste com TalkBack/VoiceOver. Auditoria: `prompts/auditoria-usabilidade-acessibilidade.md`.

## 7. Implementação (Next.js)

```css
/* app/globals.css — copiar os tokens da seção 2 */
:root { --bg:#F6F8F9; --surface:#FFFFFF; --ink:#102A3A; --ink-soft:#3D5566;
  --line:#D5DEE4; --line-strong:#7A8E9B; --blue:#0A5BA8; --blue-tint:#E3EEF8;
  --green:#1D6E45; --green-tint:#E2F2E8; --amber:#7A4F00; --amber-tint:#FFF1CC;
  --red:#A61B1B; --red-tint:#FCE6E4; --patient-bg:#FFFFFF; --patient-ink:#0B1F2B; }
@media (prefers-color-scheme: dark) { :root:not([data-theme="light"]) {
  --bg:#0D1820; --surface:#13222C; --ink:#E6EEF2; --ink-soft:#A9BCC8;
  --line:#2A3D4A; --line-strong:#6F8796; --blue:#7DB8F0; --blue-tint:#15324A;
  --green:#7FD3A3; --green-tint:#123326; --amber:#F2C14E; --amber-tint:#3A2C08;
  --red:#FF9A90; --red-tint:#3D1715; --patient-bg:#0B1720; --patient-ink:#F2F7FA;
  color-scheme: dark; } }
```

- Fontes via `next/font/google` (`Atkinson_Hyperlegible_Next`, `Atkinson_Hyperlegible_Mono`) com `display: "swap"`.
- Modo Paciente: classe `.patient` no contêiner troca a escala de texto (variáveis `--text-*`).
- Se usar Tailwind, mapear as cores para `theme.extend.colors` apontando para as variáveis CSS; não usar a paleta padrão do Tailwind.
- Componentes em `components/ui/` com os nomes desta seção: `VaccineSearch`, `CitationChip`, `VaccineSheet`, `AiAnswer`, `NotInManual`, `LanguageLevel`, `PatientView`, `AlarmCard`, `DoseStamp`, `VaccinationTimeline`.

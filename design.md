# Design dos Agent Apps do InfiniteStack

Guia de design e UX para construir Agent Apps que **parecem nativos** do InfiniteStack (IS). O [README.md](README.md) cobre o contrato técnico (empacotamento `.ispz`, manifest, datasource, build). Este documento cobre o que torna um app **coeso visualmente** com o ecossistema IS e o que é necessário criar para um novo app seguir essa identidade.

> **Referência viva: o kit [`app-shell/`](app-shell/).** Ele traz o CSS e o JS da moldura comum (`isp-shell.css`, `isp-shell.js`), as fontes embarcadas, uma página de exemplo que abre direto no navegador ([`app-shell/exemplo.html`](app-shell/exemplo.html)) e as fontes do artefato de design ([`app-shell/design/`](app-shell/design/)). Quando em dúvida, copie dele.

---

## 1. Filosofia

Um Agent App abre **em aba nova** a partir do *Agent Fleet* do IS, na rota do próprio app (`/api/plugins/{id}/`), sem o menu e o cabeçalho do IS. Isso define tudo:

1. **Uma moldura igual em todo app.** Todo app tem o mesmo **shell**: app bar no topo, rail de telas à esquerda e barra da página acima do conteúdo (§4). Quem passa de um app para outro encontra os mesmos controles nos mesmos lugares: voltar ao IS, suporte, configurações. Cada app escolhe só três coisas: **nome, ícone e uma cor** (`--app`).
2. **O corpo é do app.** Dentro da moldura, cada tela é livre e montada com os componentes do kit (§5). Prefira painéis, abas e modais dentro da tela a navegar entre páginas; trocar de tela é trocar o conteúdo, não recarregar.
3. **Tema escuro por padrão.** O IS é uma aplicação dark e o kit usa os mesmos tokens do front do IS. O app pode oferecer um **modo claro opcional**, com os tokens claros do IS, ligado por quem usa no botão de tema do app bar; a receita está em "Modo claro e escuro" no [README.md](README.md).
4. **Denso e técnico.** O público é operacional/analítico. Fontes pequenas (11–15px), muita informação por área, rótulos em caixa-alta discretos — não um marketing landing page.
5. **Tudo embarcado.** Sem CDN, sem fonte externa, sem chamada de rede para terceiros. Todo CSS, JS, fonte e biblioteca vivem dentro do pacote (ver §7).

---

## 2. Tokens de cor

Os tokens vêm do `tokens.css` do front do IS e são declarados em [`app-shell/isp-shell.css`](app-shell/isp-shell.css). Use as variáveis, nunca o hexadecimal: é o que faz o modo claro funcionar.

| Variável | Escuro | Claro | Uso |
|---|---|---|---|
| `--is-bg` | `#0d141d` | `#f7f9fc` | fundo da página |
| `--is-s0` | `#080f17` | `#ffffff` | app bar, rail, faixa inferior |
| `--is-s1` | `#151c25` | `#ffffff` | painéis, cards |
| `--is-s2` | `#192029` | `#f1f4f9` | campos, métricas, hover de item |
| `--is-s3` | `#232a34` | `#e4e9f0` | chips, item ativo, hover de botão |
| `--is-line` / `--is-line2` | branco 8% / 16% | ardósia 10% / 20% | divisórias / contorno de controle |
| `--is-text` / `--is-text2` | `#dce3f0` / `#c0c7d5` | `#111827` / `#374151` | texto principal / secundário |
| `--is-muted` | `#98a1b0` | `#5b6472` | rótulos e legendas (contraste 4.5:1) |
| `--is-blue` | `#0091ff` | `#0072d1` | foco e links: o azul do IS |
| `--is-ok` / `--is-warn` / `--is-err` | `#10b981` / `#f59e0b` / `#ef4444` | iguais | status |
| `--is-ai` | `#8b5cf6` | igual | recursos de IA (ex.: perguntar ao Insights) |
| `--app` / `--app-ink` / `--app-soft` | do app | do app | a cor do app, o texto sobre ela, o fundo do item ativo |

Regras de uso:

- **A cor do app (`--app`) aparece pouco:** no ícone do app bar, no botão da ação principal, no item ativo do rail, na aba ativa e na seleção. Um único ponto dessa cor por contexto guia o olho. Escolha uma cor com contraste de 4.5:1 com o `--app-ink` que vai por cima.
- **Foco, links e "isto é do IS" usam o azul do IS** (`--is-blue`), nunca a cor do app.
- Fundos sobem em camadas: `--is-bg` → `--is-s1` → `--is-s2` → `--is-s3`. No tema escuro, nunca use branco puro como fundo de bloco.
- **Cores que significam algo são fixas:** status, categorias, séries de gráfico e escalas de valor não mudam com o tema nem com o app. Escalas semânticas (péssimo→excelente) vão de `--is-err` a `--is-ok`, passando por `--is-warn`; prefira escalas que também mudem de luminosidade, não só de matiz.
- App que ainda usa os tokens antigos (`--bg`, `--surface`, `--accent`…) pode apontá-los para os novos (`--surface: var(--is-s1)`) e migrar aos poucos.

---

## 3. Tipografia

Três famílias, embarcadas em `app-shell/fonts/` (SIL OFL 1.1) e declaradas pelo `isp-shell.css`. **Não importe Google Fonts.**

| Família | Variável | Para quê |
|---|---|---|
| **Inter** | `--is-sans` | todo o texto da interface |
| **Plus Jakarta Sans** | `--is-display` | nome do app, títulos de tela e de seção |
| **JetBrains Mono** | `--is-mono` | números, IDs, código, fórmulas (alinhamento tabular) |

Escala:

- Nome do app no app bar: **15px / 700** (display)
- Título de tela (barra da página): **16px / 700** (display); título de seção dentro da tela: **18–20px / 700**
- Rótulo de seção (`.isp-eyebrow`): **11px / 600**, caixa-alta, `letter-spacing: .07em`, `--is-muted`
- Corpo, campos, tabelas: **13px**; rótulo de campo: **12px** `--is-muted`
- Valor de métrica: **18px / 600** mono; legendas e unidades: **11px** `--is-muted`

---

## 4. Layout: o shell

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ ← IS │ ▣ Nome do App  v1.2.0 │ contexto │   [ Buscar…  Ctrl K ]   │ ● status │ ▷ ? ! ⚙ ◍ ☾ │  app bar 56px
├────┬─────────────────────────────────────────────────────────────────────────┤
│ ▣  │ Caminho / Tela atual                              [Secundária] [Primária] │  barra da página 48px
│Tela├──────────────┬─────────────────────────────────────────┬────────────────┤
│ ▣  │ painel       │ conteúdo                                │ inspetor       │
│Tela│ (opcional)   │ (mapa, tabela, gráfico…)                │ (opcional)     │
│    │ ~300px       │                                         │ ~340px         │
│ ⋮  ├──────────────┴─────────────────────────────────────────┴────────────────┤
│Docs│ faixa inferior (opcional: linha do tempo, paginação)                    │
└────┴─────────────────────────────────────────────────────────────────────────┘
 rail 80px
```

- **O corpo é travado no viewport** (`body.isp-body`: `height: 100vh; overflow: hidden`): só os painéis rolam (`.isp-scroll`). Em grid, use `minmax(0, 1fr)` nas trilhas que contêm conteúdo largo, para nada esticar a página.
- **App bar** (`.isp-appbar`, 56px): igual em todo app. Itens, ordem e regras em §4.1.
- **Rail** (`.isp-rail`, 80px): as telas do app, de 2 a 6, cada uma com ícone e rótulo curto. Itens secundários (documentação, sobre) ficam no pé do rail. O item ativo tem `aria-current="page"`. App de uma tela só pode omitir o rail (a grade vira só a tela).
- **Barra da página** (`.isp-pagebar`, 48px): diz onde a pessoa está (título ou caminho, `.isp-crumbs`) e traz as **ações da tela** à direita. A ação principal é o único botão na cor do app.
- **Corpo da tela:** livre. Padrões recorrentes: painel de controles à esquerda (~300px), conteúdo ao centro, inspetor do item escolhido à direita (~340px) e uma faixa inferior (linha do tempo, paginação). Painel e inspetor são opcionais.
- **Tela estreita:** abaixo de 900px o app bar esconde os rótulos e a busca vira só ícone; abaixo de 640px o rail vai para o rodapé. O kit já faz isso.

### 4.1 App bar

Da esquerda para a direita, sempre nesta ordem. Um item que o app não tem **some sem deixar buraco** e os outros não mudam de ordem.

| # | Item | Obrigatório? | Regra |
|---|---|---|---|
| 1 | **Voltar ao IS** | sim | Seta + **logo do InfiniteStack** (`isp-shell/is-logo.svg`) + "InfiniteStack". Link para o *Agent Fleet* do IS (`<origem>/agents/fleet`, montado pelo `isp-shell.js` com `data-isp-back`). Sempre o primeiro item. |
| 2 | **Identidade do app** | sim | Ícone 32px: o `icon.png` da raiz do repo desenhado na cor do app (README, "Ícone do app"), ou um SVG na cor `--app`; nome (`<h1>`) e `Agent App · v<versão>`. A versão é a do manifesto. |
| 3 | Contexto de dados | não | De onde o app lê: tabela, projeto, conjunto. Texto curto. |
| 4 | Busca do app | não | Procura nos objetos do próprio app, não no IS. `Ctrl K` / `⌘K` abre (`data-isp-search`). |
| 5 | Status | não | Bolinha (`ok` / `warn` / `err` / `busy`) + frase curta + detalhe (`há 2 h`). Clicar leva à tela que explica o status. |
| 6 | Vídeos de ajuda | não | Só se o app tem vídeos. |
| 7 | **Suporte** | sim | Abre o chamado do kit de suporte do IS (`ISSupport.open()`). Pode abrir um menu com chamado, documentação e vídeos (§6). |
| 8 | Avisos | não | Eventos do próprio app (falhas, dados novos). Bolinha quando há novidade. |
| 9 | **Configurações** | se o app tem | Só desenhado para `ADMIN`/`SCICROP` (decidido no servidor; README, "App bar"). |
| 10 | **Idioma** | sim | Menu com português (Brasil), inglês e espanhol (`isp-i18n.js` do kit; README, "Idiomas"). |
| 11 | Tema | se o app tem modo claro | Lua no escuro, sol no claro. |

- Itens 1–4 ficam à esquerda/centro; status e ações (6–11), à direita, separados por divisórias de 1px (`.isp-divider`).
- **Sem usuário no app bar.** Quem está logado é a mesma pessoa do IS, e o `X-IS-Username` traz o id, não o nome: não mostre conta, avatar nem iniciais.
- **Ações do shell são botões de ícone com dica** (`.isp-ib`, 34px, SVG 18px em `currentColor`, `title` + `aria-label`).
- **Nada do app no app bar.** A ação de uma tela (salvar, exportar, executar) vai na barra da página ou no corpo.

---

## 5. Componentes

Catálogo do que os apps reaproveitam, todos em [`isp-shell.css`](app-shell/isp-shell.css) e mostrados em [`app-shell/exemplo.html`](app-shell/exemplo.html). Reuse estes; não invente variações.

| Componente | Classe | Características |
|---|---|---|
| **Botão** | `.isp-btn` (+ `-primary`, `-ghost`, `-danger`, `-sm`) | 34px (28px no `-sm`), raio 8px. Primário: fundo `--app`, texto `--app-ink`, um por contexto. Secundário: `--is-s2` com contorno. Discreto: sem fundo. Perigo: contorno vermelho. |
| **Botão de ícone** | `.isp-ib` | 34px, SVG 18px, sempre com `title` e `aria-label`. |
| **Campo** | `.isp-label` + `.isp-input` | Rótulo 12px `--is-muted` em cima; campo 34px, fundo `--is-s2`, foco no azul do IS. `.isp-mono` para código e números. |
| **Controle segmentado** | `.isp-seg` | Escolha entre 2–5 opções curtas (`aria-pressed`). |
| **Abas** | `.isp-tabs` | Dentro de uma tela; a ativa tem sublinhado na cor do app (`aria-selected`). Telas do app vão no rail, não em abas. |
| **Chip** | `.isp-chip` (+ `ok`, `warn`, `err`, `info`) | Pílula 22px, 11px, fundo tonal. |
| **Status** | `.isp-dot` (+ `ok`, `warn`, `err`, `busy`) | Bolinha 8px com halo; `busy` pulsa. |
| **Card** | `.isp-card` | `--is-s1`, borda `--is-line`, raio 12px. |
| **Métrica** | `.isp-metric` | `--is-s2`, rótulo 11px + valor 18px mono. |
| **Tabela** | `.isp-table` + `.isp-pager` | Cabeçalho caixa-alta 11px, linhas 13px, `aria-sort` e seta na coluna ativa. **Sempre ordena e pagina** — ver abaixo. |
| **Popover / menu** | `.isp-pop` + `.isp-menu-item` | Fundo `--is-s2`, raio 12px, sombra de sobreposição. Abre por um botão com `data-isp-pop`; fecha com clique fora ou `Esc`. |
| **Modal** | do app | `position: fixed; inset: 0`, fundo `rgb(0 0 0 / .6)`, painel `--is-s1` com raio 12px. |
| **Vazio** | `.isp-empty` | Ícone SVG, frase em negrito, explicação do que fazer e, se couber, um botão. |
| **Carregando** | `.isp-spinner` | Spinner CSS na cor do app. Nunca GIF externo. |

Geometria geral: raio 6px (chips), 8px (controles), 12px (cards, tabelas, modais); espaçamentos múltiplos de 4px; divisórias `1px solid var(--is-line)`. Ícones: SVG inline de traço (1.8px, `currentColor`), sem biblioteca de ícones de CDN; **sem emoji** na interface.

### Tabelas: ordenação e paginação

Toda tabela de dados do app **ordena e pagina**, com o mesmo comportamento do `BaseTable` do
front do IS (`infinitestack-front`, `docs/ARCHITECTURE.md` §51). Quem usa o IS e abre o app
deve encontrar a tabela funcionando do mesmo jeito. O visual continua o do app (§2–§5); o que
segue é só o **comportamento**.

**Ordenação**

- **Toda coluna ordena.** As únicas exceções são colunas sem valor (ações, ícones).
- Clique no cabeçalho alterna **crescente → decrescente → ordem original**. Clicar em outra coluna
  começa em crescente. Só uma coluna ordena por vez.
- Indicador no cabeçalho: seta ↑/↓ na coluna ativa, em `--accent`; nas outras, a seta aparece só no hover/foco.
- Comparação: números e datas pelo valor (não pelo texto formatado: `9` antes de `10`,
  `02/01/2026` depois de `31/12/2025`). Texto em ordem natural e sem diferenciar
  maiúsculas/acentos: `Intl.Collator('pt-BR', { numeric: true, sensitivity: 'base' })`.
- **Vazios** (`null`, `''`, `NaN`, "—") **ficam no fim** nas duas direções. Empate mantém a ordem
  original (sort estável).
- Mudar a ordenação **volta para a página 1**.
- Acessibilidade: o `<th>` tem `aria-sort="ascending|descending|none"` e o rótulo é um `<button>`,
  para funcionar pelo teclado.

**Paginação**

- **25 linhas por página** por padrão; o seletor "Linhas por página" oferece **10 / 25 / 50 / 100**.
  Trocar o tamanho volta para a página 1.
- Rodapé da tabela: **"26–50 de 120"**, o seletor de linhas por página e a navegação
  **primeira · anterior · números · próxima · última**. Os números mostram a primeira, a última e
  a atual ±1, com "…" nos saltos (`1 … 5 6 7 … 20`). Primeira/anterior ficam desabilitados na
  página 1, e próxima/última na última página.
- Com uma página só, a navegação some (o intervalo e o seletor continuam). Sem linhas, o rodapé
  some e fica o placeholder vazio (§5).
- Se a lista encolher (filtro, exclusão) e a página atual deixar de existir, vá para a última página.
- Em tela estreita os números de página viram "Página X de Y".

**No navegador, use o `isp-table.js` do kit**, que já faz tudo o que está acima:

```js
const table = ISPTable.mount(document.getElementById('lista'), {
    columns: [
        { key: 'name', label: () => I18N.t('col.name') },
        { key: 'total', label: () => I18N.t('col.total'), type: 'number' },
        { key: 'createdAt', label: () => I18N.t('col.created'), type: 'date', render: (row, td) => { td.textContent = fmt(row.createdAt); } },
        { key: 'actions', label: '', sortable: false, render: (row, td) => td.appendChild(botoes(row)) }
    ],
    empty: () => I18N.t('list.empty')
});
table.setRows(lista);                         // ao carregar; refresh() no app-locale
```

**Onde ordenar e paginar**

- **No navegador**, quando o endpoint devolve a lista inteira e ela é pequena (até alguns milhares
  de linhas). O JS ordena a lista completa e depois fatia a página.
- **No servidor**, quando a lista é grande ou cresce sem limite (histórico, execuções, dados de
  tabela). O endpoint do app recebe `page` (começa em 1), `size`, `sort` (chave da coluna) e
  `dir` (`asc`|`desc`; sem `sort` = ordem padrão), e devolve `{ "items": [...], "total": N }`.
  A ordenação do servidor segue as regras acima (`NULLS LAST` nas duas direções e um desempate
  fixo, como `ORDER BY <col> <dir> NULLS LAST, id`). A coluna de `sort` é validada contra uma lista
  fixa de colunas permitidas, nunca concatenada direto no SQL.
- Nunca ordene só a página visível: com a paginação ligada, a ordenação vale para a lista inteira.

---

## 6. Navegação, chamadas e suporte

- **Não** use `target="_blank"` para navegar o próprio app nem redirecionamentos de página inteira. Tudo é XHR/`fetch` para a própria API do plugin. A exceção é a página de suporte (`{base_path}/support`), que o kit abre.
- Chamadas vão para `BASE + '/api/...'`, onde `BASE` é o `pluginBasePath`. O proxy do IS resolve tudo na mesma origem — **não há CORS** e não deve haver URL absoluta com host.
- Injete o base path no JS via Thymeleaf inline (padrão canônico):

```html
<script th:inline="javascript">
    const BASE = /*[[${pluginBasePath}]]*/ '/api/plugins/meu-agent';
    fetch(BASE + '/api/model-status').then(r => r.json()).then(render);
</script>
```

  O comentário `/*[[...]]*/` é substituído pelo valor real em runtime e o literal serve de fallback no dev local.
- **Suporte:** todo `isp-*.html` inclui o kit do IS no `<head>` e o app tem `isp-support.html` (contrato no [README](README.md#suporte-kit-e-isp-supporthtml)). Com o shell, o botão **Suporte** fica no app bar: o kit vai com `data-is-support-button="off"` e o botão (`data-isp-support`) chama `ISSupport.open()`. Se o app tem documentação ou vídeos, o botão pode abrir um menu (`.isp-pop`) com **Abrir chamado** em primeiro. `{base_path}/_is/` é do IS: nenhuma rota do app ali.
- Estados longos (treino de modelo, carga de dados) → faça **polling** de um endpoint de status e reflita no status do app bar (`ISPShell.setStatus('busy', …)`); desabilite o botão de ação enquanto ocupado.
- **Voltar ao IS** é a única navegação para fora do app: o link do app bar leva ao *Agent Fleet* na mesma aba.

---

## 7. Regras de assets

Decorrem de `web.local_assets_only: true` no manifest:

1. **Sem CDN, sem origem externa.** Nada de `https://cdn...`, `fonts.googleapis.com`, etc. O IS pode rodar offline/air-gapped.
2. **CSS e JS da própria app vão inline** no `isp-index.html` (dentro de `<style>` e `<script th:inline>`). É aceitável e preferido para apps de uma tela — mantém o pacote simples.
3. **Bibliotecas de terceiros são vendoradas** em `src/main/resources/static/` e referenciadas pelo caminho do plugin:

   ```html
   <link rel="stylesheet" th:href="@{${pluginAssetsPath} + '/maplibre-gl.css'}">
   <script th:src="@{${pluginAssetsPath} + '/maplibre-gl.js'}"></script>
   ```

4. **Sempre** use `th:href`/`th:src` com `${pluginAssetsPath}` — nunca caminho absoluto. O `PluginWebConfig` mapeia `pluginBasePath + "/assets/**"` → `classpath:/static/`.
5. Ícones: SVG inline (preferido) ou um sprite local. Sem icon-font de CDN.
6. Fontes: as do kit (`isp-shell/fonts/`), referenciadas pelo próprio `isp-shell.css` com caminho relativo.

---

## 8. A página de status (`isp-status.html`)

Obrigatória, mínima, **não** precisa do tema completo — é uma página de diagnóstico, não de UX. Padrão:

```html
<body>
    <div class="kv"><span class="k">plugin:</span> meu-agent</div>
    <div class="kv"><span class="k">status:</span> <span th:text="${pluginStatus}">unknown</span></div>
    <div class="kv"><span class="k">path:</span>   <span th:text="${pluginPath}">—</span></div>
</body>
```

Fundo `#0d141d`, texto `#dce3f0`, chave em `#98a1b0`. Só isso.

---

## 9. O que é necessário criar para um novo app seguir a identidade

Checklist de design (complementa o checklist técnico do README):

- [ ] Pasta `isp-shell/` do [kit](app-shell/) copiada para `src/main/resources/static/` e `isp-shell.css`, `isp-shell.js` e `isp-i18n.js` incluídos em todo `isp-index.html` (README, "App bar e shell").
- [ ] `icon.png` na raiz do repo: PNG 512x512, fundo transparente, desenho em uma cor só. É o ícone da loja e do app bar (README, "Ícone do app").
- [ ] `--app`, `--app-ink` e `--app-soft` definidos com a cor do app (contraste 4.5:1 entre `--app` e `--app-ink`).
- [ ] **App bar** com, no mínimo, Voltar ao IS, ícone + nome + versão do app e Suporte; Configurações só para admin; os opcionais na ordem de §4.1.
- [ ] **Rail** com as telas do app (se tiver mais de uma) e **barra da página** em cada tela, com a ação principal na cor do app.
- [ ] Tema **escuro** por padrão com os tokens `--is-*`; nenhuma cor de superfície ou texto em hexadecimal no CSS do app. Modo claro só como opção do botão de tema, seguindo "Modo claro e escuro" do README.
- [ ] `body.isp-body` travado em `100vh`; scroll só nos painéis.
- [ ] Inter, Plus Jakarta Sans e JetBrains Mono do kit; nenhuma fonte de fora do pacote.
- [ ] **Zero CDN**: CSS/JS do app no template ou em `static/`; libs de terceiros em `static/` via `pluginAssetsPath`.
- [ ] `const BASE = /*[[${pluginBasePath}]]*/ '...'` para todas as chamadas `fetch`.
- [ ] Ícones SVG inline com `title` + `aria-label` nos botões só de ícone; sem emoji na interface.
- [ ] Kit de suporte no `<head>` de todo `isp-*.html` com o botão flutuante desligado (`data-is-support-button="off"`) e `isp-support.html` presente (§6).
- [ ] Estados de carregamento com `.isp-spinner` e o status do app bar; botões desabilitam enquanto ocupados.
- [ ] Tabelas de dados **ordenam** (toda coluna, asc → desc → original) e **paginam** (25 por padrão; 10/25/50/100) como em [Tabelas: ordenação e paginação](#tabelas-ordenação-e-paginação).
- [ ] `isp-status.html` mínima no padrão da §8.
- [ ] Todos os templates com prefixo `isp-`.
- [ ] Texto da UI em **pt-BR, inglês e espanhol** com o `isp-i18n.js` do kit: nenhuma frase fixa no HTML sem `data-i18n` nem no JS sem `I18N.t` (README, "Idiomas").

> Atalho recomendado: comece de [`app-shell/exemplo.html`](app-shell/exemplo.html) — troque nome, ícone e cor, apague as telas de exemplo e ponha as suas dentro de `.isp-screen`. Para formulário → resultado, o `recomendador-manejo` deste repositório mostra o fluxo (ainda no visual anterior ao kit).

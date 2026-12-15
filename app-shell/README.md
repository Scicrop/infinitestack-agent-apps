# App shell — a moldura comum dos Agent Apps

Kit que todo Agent App copia para ter a mesma moldura: **app bar** (voltar ao IS, identidade do
app, suporte, configurações…), **rail** com as telas e **barra da página**, com os tokens, as
fontes e os componentes do front do IS. As regras de design estão em [../design.md](../design.md)
§1–§5; o contrato técnico, em [../README.md](../README.md), "App bar e shell".

Versão do kit: **1.0.0** (no cabeçalho de `isp-shell.css` e `isp-shell.js`).

| Arquivo | O que é |
|---|---|
| [`isp-shell.css`](isp-shell.css) | Tokens (escuro e claro), fontes, app bar, rail, barra da página e componentes. Tudo com prefixo `isp-` / `--is-` |
| [`isp-shell.js`](isp-shell.js) | Comportamento: voltar ao IS, popovers, suporte, `Ctrl K`, tema, rail, status. Sem dependências |
| [`isp-table.js`](isp-table.js) | Ordenação e paginação de tabela de dados (`ISPTable.mount`), com o comportamento do design.md. Sem dependências |
| [`isp-i18n.js`](isp-i18n.js) | Idiomas pt-BR, en e es: `I18N.register`, `I18N.t`, `data-i18n*`, menu de idioma. Sem dependências |
| [`is-logo.svg`](is-logo.svg) | O logo do InfiniteStack, usado no item Voltar ao IS (o mesmo do front, legível nos dois temas) |
| [`fonts/`](fonts/) | Inter, Plus Jakarta Sans e JetBrains Mono (latin, variáveis, `woff2`) com as licenças SIL OFL 1.1 |
| [`exemplo.html`](exemplo.html) | Página de exemplo que abre direto no navegador: o shell completo, o guia (anatomia, estrutura, tokens, regras), os componentes e uma tabela |
| [`design/`](design/) | Fontes do artefato de design (Design canvas do Claude) com o kit: guia, app bar e rail editáveis |

## Usar num app

```bash
mkdir -p src/main/resources/static/isp-shell
cp -r ../infinitestack-agent-apps/app-shell/{isp-shell.css,isp-shell.js,isp-i18n.js,isp-table.js,is-logo.svg,fonts} src/main/resources/static/isp-shell/
```

O `step2-stage-package.sh` do app já copia `static/` para dentro do jar; nada muda no `.ispz`.
Depois, siga o README do contrato ("App bar e shell"): `<head>`, `<body class="isp-body">`,
marcação do app bar copiada de `exemplo.html` e os atributos `isAdmin` e `appVersion`
no controller.

## Abrir o exemplo

Abra `exemplo.html` no navegador (arquivo local, sem servidor). O botão de tema alterna o modo
claro; o rail troca as telas de exemplo pelo evento `isp-screen`.

## Mudar o kit

- Mudança no kit é mudança de contrato: suba a versão no cabeçalho dos dois arquivos, atualize
  `exemplo.html` e, se mudar uma regra, o design.md e o README no mesmo PR.
- Cores: só os valores do `tokens.css` do front do IS. Cor nova de um app não entra aqui: é `--app`
  no CSS do próprio app.
- Os apps carregam uma cópia: cada um adota a versão nova na próxima release dele.

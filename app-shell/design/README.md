# Artefato de design do kit

Fontes do artefato de design do kit de Agent App, no formato do **Design canvas** do Claude
(`.dc.html` + `canvas.json`). É o desenho genérico, sem nenhum app real: serve para discutir e
evoluir o shell antes de mexer em `../isp-shell.css`.

| Arquivo | Prancha |
|---|---|
| `Main.dc.html` | Guia do kit: anatomia do app bar, a mesma moldura em apps diferentes, estrutura da tela, tokens, componentes e regras |
| `AppBar.dc.html` | O app bar como componente, com nome, versão, ícone, cor, contexto, busca, status e admin como propriedades |
| `Rail.dc.html` | O rail como componente |
| `shell.css` | Estilo das pranchas (só do desenho; os apps usam `../isp-shell.css`) |
| `is-logo.svg` | Logo do InfiniteStack no app bar (publique como asset, como o `shell.css`) |
| `canvas.json` | Posição das pranchas no canvas |

Para editar: crie um artefato do tipo Design no Claude, envie estes arquivos para `project/`,
publique `shell.css` como asset e troque o `href="./shell.css"` das pranchas pela URL do asset.
O resultado aprovado volta para cá e, quando muda uma regra, para o `isp-shell.css`, o
`exemplo.html`, o design.md e o README no mesmo PR.

As pranchas usam Google Fonts só para a prévia no canvas; um app nunca faz isso (tudo embarcado).

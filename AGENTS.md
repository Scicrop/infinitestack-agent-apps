# AGENTS.md — guia para agentes de código

Guia operacional para agentes de IA (Claude Code, Codex, Cursor etc.) que trabalham neste
repositório ou criam um Agent App a partir dele. Arquitetura em [ARCHITECTURE.md](ARCHITECTURE.md);
contrato técnico completo em [README.md](README.md); identidade visual em [design.md](design.md).
Este arquivo resume o que **não pode ser violado** e registra as convenções que o código já segue.

## O que é este repositório

O **contrato dos Agent Apps** do InfiniteStack (IS) e o app de exemplo. Um Agent App é uma aplicação
Spring Boot 3.3 / Java 17 empacotada como `.ispz`, que o `infinitestack-back` instala, sobe como
subprocesso numa porta dinâmica e proxeia em `/api/plugins/{plugin_id}/**`. O usuário abre o app a
partir de *Agents → Apps*, **numa aba nova**, como um painel Thymeleaf. O host cuida de autenticação,
RBAC, porta e credenciais de banco; o app não cuida de nada disso.

Aqui ficam toda a definição de um Agent App e a forma de montá-lo:

| Arquivo | O que define |
|---|---|
| [README.md](README.md) | Contrato técnico: estrutura, `pom.xml`, manifesto, permissões, env vars, classes obrigatórias, banco, templates, suporte, build, `.ispz`, CLI, portas internas, app bar e shell, modo claro, checklist |
| [design.md](design.md) | Identidade visual e UX (shell, tokens, componentes, tabelas, navegação) |
| [`app-shell/`](app-shell/) | Kit da moldura comum que todo app copia: `isp-shell.css`, `isp-shell.js`, fontes, `exemplo.html` e as fontes do artefato de design (`app-shell/design/`) |
| [AGENT_APPS_CONFIG.md](AGENT_APPS_CONFIG.md) | Configuração própria do app em JSON + JSON Schema, sobrescrita por instância e tela de Configurações |
| [AGENT_APPS_WORKFLOWS_COMMUNICATION.md](AGENT_APPS_WORKFLOWS_COMMUNICATION.md) | Disparar, acompanhar e parar workflows do IS pela porta interna (back#1280) |
| [HOW_TO_CREATE_GRAALVM_AGENT_APPS.md](HOW_TO_CREATE_GRAALVM_AGENT_APPS.md) | App novo como executável nativo GraalVM (back#1369) |
| [HOW_TO_PORT_TO_GRAALVM_AGENT_APPS.md](HOW_TO_PORT_TO_GRAALVM_AGENT_APPS.md) | Portar um app JVM existente para nativo |
| [HOW_TO_CREATE_PYTHON_AGENT_APPS.md](HOW_TO_CREATE_PYTHON_AGENT_APPS.md) | App em Python (FastAPI/ASGI, `"runtime": "python"`), também em host de apps Kubernetes (back#1416, back#1419) |
| [`recomendador-manejo/`](recomendador-manejo/) | App de exemplo completo (pacote `com.infinitestack.recomendador`) |
| [`python-demo-app/`](python-demo-app/) | Exemplo mínimo de app Python (`scripts/build-ispz.sh`) |

**Os apps não moram aqui.** Cada app é um repositório próprio em `../apps/<nome>/`
(`github.com/scicrop-dev/<nome>`, só `main`) e segue este contrato. Os apps que viviam aqui
(barry, chatbots, dbviewer, weather-hub, forms) foram movidos para `../apps/*-agent-app` em
2026-11-26; o `satellite-hub`, em 2026-10-27 (`../apps/satellite-hub-agent-app/`). App novo: repo
novo em `../apps/<nome>/`, registrado no workspace com `./setup.sh add apps/<nome>`.

## Comandos

Não há build na raiz: entre na pasta do app. Requisitos: JDK 17, `mvn` no PATH (os scripts chamam
`mvn`, não há Maven wrapper commitado — `.mvn/` está no `.gitignore` de cada app), `zip` e
`sha256sum`.

```bash
cd recomendador-manejo/      # ou ../apps/<nome>/

mvn test                     # testes unitários (sem banco), nos apps que têm src/test

# empacotar: jar → staging + checksums → out/<plugin_id>-<versão>.ispz
./scripts/build-all.sh
#   = scripts/step1-build-jar.sh      mvn -q -DskipTests clean package → build/plugin.jar
#     scripts/step2-stage-package.sh  copia package-layout/<plugin_id>/ para build/staging/ e gera checksums.sha256
#     scripts/step3-create-ispz.sh    zipa o staging; versão lida do plugin-manifest.json do staging

# rodar local (fora do IS) contra um Postgres de dev
mvn spring-boot:run
#   abre em http://localhost:8080/api/plugins/<plugin_id>/
#   defaults de application.properties: jdbc:postgresql://localhost:5432/postgres, usuário postgres
#   sobrescreva com IS_DATASOURCE_URL / IS_DATASOURCE_USERNAME / IS_DATASOURCE_PASSWORD
```

- Rode `build-all.sh` antes de declarar uma mudança pronta: é o critério de "build limpo" do checklist.
- App nativo (GraalVM): `scripts/build-native.sh`, ver HOW_TO_CREATE_GRAALVM_AGENT_APPS.md.
- App Python: `python-demo-app/scripts/build-ispz.sh`, ver HOW_TO_CREATE_PYTHON_AGENT_APPS.md.
- Não há lint/formatter configurado (nem Checkstyle, nem Spotless). Siga o estilo do arquivo.
- Instalar num IS: CLI do IS `plugininstall -path <arquivo.ispz>`, `lsplugin`,
  `uninstallplugin -id <plugin_id>@<versão>` (definidos em `infinitestack-back/src/main/resources/cli_cmds.json`).

## Regras invioláveis (contrato com o host)

Validadas por `ExtensionPackageService` no back.

1. **Manifesto:** `requires_host_authentication`, `requires_host_authorization` e
   `requires_host_datasource` são `true`; `allows_own_user_store` e `allows_own_datasource` são
   `false`; `web.thymeleaf` e `web.local_assets_only` são `true`.
2. **`base_path` = `/api/plugins/{plugin_id}`**, e todo controller mapeia sob
   `${infinitestack.plugin.base-path}`. `{base_path}/_is/` é do IS: nenhuma rota do app ali.
3. **Endpoints obrigatórios:** `GET {base_path}/api/runtime-health` → `"ok"` (`PluginRuntimeController`,
   sem tocar no banco) e `GET {base_path}/` → template `isp-index` (`AgentPanelController`).
4. **Templates começam com `isp-`.** `isp-index.html` e `isp-status.html` são obrigatórios;
   `isp-support.html` é obrigatório em app novo, com o kit `_is/support-kit.js` no `<head>` de todo
   `isp-*` (README, "Suporte: kit e `isp-support.html`").
5. **Sem rede externa no front.** Nada de CDN, Google Fonts ou origem de terceiros. CSS/JS do app
   inline no template ou em `src/main/resources/static/`, libs vendoradas, sempre via
   `th:src="@{${pluginAssetsPath} + '/...'}"`. Exceção conhecida (fora deste repo): o `satellite-hub`
   busca **dados** (não código) de terceiros no navegador — tiles de base, COGs e tiles renderizados.
6. **Chamadas do front** usam `const BASE = /*[[${pluginBasePath}]]*/ '...'` e `fetch(BASE + '/api/...')`.
   Nada de URL absoluta com host nem `window.top`.
7. **Credenciais vêm do host.** Nunca hardcode URL, usuário ou senha de banco, nem chaves de LLM.
   Use `${VAR:default}` em `application.properties` (senha com default vazio). Em produção o host
   injeta `SPRING_DATASOURCE_*` (não `IS_DATASOURCE_*`, que só serve de default local) e, para
   destino Oracle, `ORACLE_DATASOURCE_*`; escolha pelo `IS_DESTINATION_DB`. Lista
   completa das env vars em ARCHITECTURE.md.
8. **`supported_destination_databases`** ⊂ {`"postgres"`, `"oracle"`} (o host não aceita
   `"postgresql"`) e precisa conter o banco do host.
9. **Portas internas do host** (`/api/extensions/internal/**`) só no backend do app, com
   `IS_HOST_BASE_URL` e o token lido do ambiente. O token nunca chega ao navegador.

## Onde mexer

Todos os apps seguem o mesmo esqueleto (pacote `com.infinitestack.<app>`):

| Para… | Mexa em |
|---|---|
| Nova rota REST | `controller/` — sempre sob `@RequestMapping("${infinitestack.plugin.base-path:/api/plugins/<id>}/api/...")` |
| Tela | `src/main/resources/templates/isp-index.html` (+ JS/CSS em `src/main/resources/static/`) |
| Health check (usado pelo host no start) | `controller/PluginRuntimeController.java` → `GET {base}/api/runtime-health` = `"ok"` |
| Painel / variáveis do template / página de suporte | `controller/AgentPanelController.java` (`pluginBasePath`, `pluginAssetsPath`, `isAdmin`, `GET /support`) |
| Datasource / assets | `config/PluginDataSourceConfig.java`, `config/PluginWebConfig.java` (`{base}/assets/**` → `classpath:/static/`) |
| DDL das tabelas do app | `repository/SchemaInitializer.java` + `repository/AppSchema.java` (apps com estado próprio) |
| Configuração própria do app | `config/app-config.schema.json` + `config/app-config.json` no pacote; `GET`/`PUT {base}/api/app-config` (AGENT_APPS_CONFIG.md) |
| Chamar o host (WhatsApp, LLM, outro app, catálogo, workflows) | clientes em `service/`; porta de workflows: AGENT_APPS_WORKFLOWS_COMMUNICATION.md e `runner/HostWorkflowsClient` no `satellite-hub-agent-app` |
| Versão / metadados / gold_tables | `plugin-manifest.json` da raiz do app **e** a cópia em `package-layout/<id>/plugin-manifest.json` |
| Roles com acesso | `package-layout/<id>/config/plugin-permissions.json` |
| Arquivos do pacote / checksums | `package-layout/<id>/` e `scripts/step2-stage-package.sh` |

## Convenções e armadilhas

- **Banco:** tabelas do app vivem no schema `apps`, criado pelo app com `CREATE SCHEMA IF NOT EXISTS`,
  como `apps.<plugin_id_snake>_<tabela>` (índices `idx_<plugin_id_snake>_...`), com todo SQL
  qualificado — nunca `search_path`. O schema vem de `infinitestack.app.schema` (default `apps`) e
  passa pelo helper `repository/AppSchema.java`, que valida o identificador antes do DDL; em app
  novo, copie o helper de um app existente. Só dado de negócio a catalogar vai para `gold` (e entra
  em `gold_tables`). Regras e motivo: README, "Banco de dados" e "Tabelas gold do app".
- **Configuração do app** não vai em `application.properties` nem `.env`: é um documento JSON
  validado por schema, com padrões no pacote e sobrescrita por instância em
  `/opt/infinitestack/etc/data/<plugin_id>.config.json`. Dado por referência, credencial só pelo
  nome. `application.properties` fica só com o contrato com o host.
- **App bar e shell:** todo app usa o kit [`app-shell/`](app-shell/) copiado para
  `static/isp-shell/` (`isp-shell.css`, `isp-shell.js`, `isp-i18n.js`, `is-logo.svg`, `fonts/`): app bar, rail com as telas e
  barra da página. App bar, nesta ordem: Voltar ao IS (seta + logo do IS, `data-isp-back`, vai ao *Agent Fleet*),
  ícone + nome + versão, e os opcionais contexto, busca, status, vídeos, **Suporte**
  (`ISSupport.open()`, kit com `data-is-support-button="off"`), avisos, **Configurações** (só
  `ADMIN`/`SCICROP`, decidido no servidor com `th:if` e `403` nas rotas), idioma e tema; sem usuário/avatar. Um
  item ausente some sem deixar buraco; nenhuma ação do app no app bar. Regras: design.md §4,
  README "App bar e shell". Ao mexer no header de um app antigo, leve-o para o shell.
- **Idiomas:** interface em pt-BR, inglês e espanhol com o `isp-i18n.js` do kit; textos do app em
  `static/app/messages.js` (`I18N.register`), `data-i18n*` no HTML e `I18N.t` no JS, `I18N.tag` no
  `Intl`. Escolha em `localStorage['isp.locale']` (todos os apps), senão o `is.locale` do IS.
  README, "Idiomas".
- **Ícone do app:** `icon.png` na raiz do repo (PNG 512x512, fundo transparente, desenho em uma
  cor só). É a imagem do card na loja (enviada no admin do hub, não vai no manifesto) e o ícone do
  app bar: o `maven-resources-plugin` copia para `static/app/icon.png` e o `.isp-logo-icon` do kit
  o desenha na cor do app. Não declare `<resources>` no pom (desliga o filtro do `app.version`).
  Receita: README, "Ícone do app".
- **UI:** siga [design.md](design.md): tokens `--is-*` do front do IS (tema escuro por padrão; modo
  claro opcional, README "Modo claro e escuro": cores só em variáveis, escolha no `localStorage`
  aplicada no `<head>`, gráficos lendo as variáveis; valide os dois modos), uma cor por app
  (`--app`) só no ícone, na ação principal e na seleção, Inter / Plus Jakarta Sans / JetBrains Mono
  embarcadas pelo kit, `body.isp-body` travado em `100vh` com scroll só nos painéis, ícones SVG
  com dica e sem emoji, `.isp-spinner` e o status do app bar para estados longos. Para uma tela
  nova, parta de `app-shell/exemplo.html`.
- **Tabelas:** toda tabela de dados ordena (toda coluna; asc → desc → original; vazios no fim) e
  pagina (25 por padrão; 10/25/50/100), igual ao `BaseTable` do front. Lista grande pagina no
  servidor (`page`/`size`/`sort`/`dir` → `{ items, total }`). Regras: design.md, "Tabelas:
  ordenação e paginação".
- **Idiomas (i18n):** um dicionário por idioma na tela (`static/app/i18n.js`, por exemplo) e
  `i18n/messages*.properties` + `Accept-Language` no backend, com testes que cobram paridade dos
  dicionários. O idioma entra no app bar como o item Idioma.
- **Autorização:** o app não autentica; confia nos cabeçalhos do proxy (`X-IS-Principal-Type`,
  `X-IS-User-Id`, `X-IS-Username`, `X-IS-Role`). Admin é `ADMIN` ou `SCICROP`. Rotas que aceitam
  token de serviço exigem `"accepts_service_tokens": true` no manifesto e checagem de
  `X-IS-Principal-Type` no app.
- **Disparar workflows/scripts pelo app:** só pelo backend do app, na porta
  `/api/extensions/internal/workflows/**` do host (back#1280), e só para os workflows que o
  administrador liberou em `/opt/infinitestack/etc/<plugin_id>-workflows.json` (fechado por
  padrão). O app pode ler esse arquivo, nunca escrevê-lo. O `<plugin_id>-workflows.json` que o app
  precisa vai documentado no README do app.
- **`src/` é a fonte de verdade; `package-layout/` é cópia.** O `step2` copia os templates de
  `src/main/resources/templates/` para o layout. Edite em `src/` e **commite as duas cópias**
  idênticas (rode o step2 ou copie antes do commit). Template novo: inclua-o no `cp` e no
  `sha256sum` do `step2` — o host recusa pacote com entrada declarada ausente ou digest divergente.
  `checksums.sha256` e `app/plugin.jar` do layout são gerados, nunca editados à mão.
- **Versão:** uma mudança que vai para o IS gera nova versão (semver) **nos três lugares juntos**:
  `pom.xml` (do projeto, não do parent), `plugin-manifest.json` da raiz e o do `package-layout/`.
  O nome do `.ispz` e o que o host registra vêm do manifesto do layout.
- **Gere o `.ispz` a partir de `origin/main` atualizada**, não da branch da feature: duas branches
  mexendo no mesmo app geram um jar sem o trabalho da outra (o satellite-hub 1.1.0 saiu assim).
- Não commite `target/`, `build/`, `out/`, `*.ispz`, `*.jar` (cobertos pelos `.gitignore`).
- Mudança de contrato com o host (manifesto, env vars, rotas internas) normalmente exige PR
  coordenado no `infinitestack-back` (`src/main/java/com/scicrop/infinitestack/extensions/`).

## Programação Java

- **KISS.** Cada implementação resolve um único problema; use Design Patterns GoF quando ajudam o
  entendimento e o reaproveitamento.
- **Fluxo back→front:** persistência → DTO → service → controller → curl de teste → frontend.
- **Nomenclatura:** camelCase inteligível. Comentários explicam *o quê* e *por quê*.
- **Não fazer:** várias features ao mesmo tempo, overengineering, abstrações prematuras, frameworks
  desnecessários.
- **Inglês em todo código:** nomes, comentários/javadoc/JSDoc e textos de UI no código-fonte (o
  texto que aparece ao usuário pode vir de i18n em pt-BR). Docs `.md`, issues e PRs: sem restrição.

## Documentação no infra

A documentação funcional do InfiniteStack (como cada recurso funciona de ponta a ponta) mora no
`infinitestack-infra`, clonado ao lado deste repo (`../infinitestack-infra/`; fora do workspace:
`https://github.com/scicrop-dev/infinitestack-infra/blob/dev/<ARQUIVO>.md`). Índice completo, com "quando ler" e palavras-chave do código:
[`../infinitestack-infra/DOCS_INDEX.md`](../infinitestack-infra/DOCS_INDEX.md).

| Assunto | Doc no infra |
|---|---|
| Manifesto, `mcp.json`, tools MCP internas | [`AGENT_APP_DEFINITIONS.md`](../infinitestack-infra/AGENT_APP_DEFINITIONS.md) |
| Tabelas gold escritas pelo app e registro no catálogo | [`HOW_REGISTER_GOLD_TABLES.md`](../infinitestack-infra/HOW_REGISTER_GOLD_TABLES.md) |
| Publicação na IS Store | [`HOW_PUBLISH_AND_APPROVE_AGENTS.md`](../infinitestack-infra/HOW_PUBLISH_AND_APPROVE_AGENTS.md) |
| Instalação/criação via `/agent/new` | [`HOW_CREATE_AGENT_WIZARD.md`](../infinitestack-infra/HOW_CREATE_AGENT_WIZARD.md) |
| Testar com o stack construído do código | [`TESTING-STACK.md`](../infinitestack-infra/TESTING-STACK.md) |
| Chamados de dentro do app (plano) | [`roadmap/suporte-agent-apps.md`](../infinitestack-infra/roadmap/suporte-agent-apps.md) |

Para achar o doc de algo que não está aqui: `grep -l "<Classe|arquivo.json|/api/rota>" ../infinitestack-infra/*.md`;
em docs longos, `grep -n '^#' <doc>.md` e leia só a seção. `roadmap/` e `ISSUE_*.md` são planos,
não o comportamento atual. Se o doc divergir do código, vale o código — e corrija o doc.

## Fluxo de git (workspace InfiniteStack)

1. Este repositório **não tem `dev`**: a base é `main`.
2. `git fetch origin` e crie a branch a partir de `origin/main` (nunca de uma base local velha):
   `git switch -c <tipo>/<assunto> origin/main`.
3. Uma branch por trabalho; um PR por repositório.
4. Antes do PR rode `mvn test` e `./scripts/build-all.sh` no app afetado. O trabalho só termina
   com o PR aberto de volta para `main`.

Commits seguem Conventional Commits em português, com o app ou o contrato como escopo:
`feat(recomendador-manejo): ...`, `chore(recomendador-manejo): versão 1.2.0`, `docs(contract): ...`.
Feature e bump de versão vão em PRs separados.

## Checklist antes de dar a tarefa por concluída

- [ ] Mudança restrita ao app em questão (ou ao contrato)
- [ ] Tabelas/índices novos em `apps.` com prefixo do `plugin_id`
- [ ] Nenhum CDN/URL externa adicionada ao front
- [ ] Templates em `src/main/resources/templates/` e `package-layout/` idênticos
- [ ] `mvn -q test` e `./scripts/build-all.sh` passam no app
- [ ] Versão bumpada nos três lugares, se for release

## Manutenção desta documentação

Toda mudança importante que afete o que está descrito em **AGENTS.md** ou **ARCHITECTURE.md** —
mudança de build/teste/empacotamento/deploy, nova integração com o host ou outro repo, contrato de
API (rotas, manifesto, cabeçalhos), env vars, fluxos de dados, convenções — deve atualizar esses
arquivos **no mesmo PR**. Revisores devem cobrar isso. O mesmo vale para o README e os guias
(`AGENT_APPS_*.md`, `HOW_TO_*.md`) quando o contrato técnico de um Agent App mudar.

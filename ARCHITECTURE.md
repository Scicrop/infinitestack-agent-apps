# Arquitetura — InfiniteStack Agent Apps

Como um Agent App funciona e se liga ao resto do InfiniteStack. Este repositório guarda o contrato
e o app de exemplo `recomendador-manejo`; os apps em produção são repos próprios em `../apps/<nome>/`,
com o mesmo modelo. Comandos e convenções do dia a dia estão em [AGENTS.md](AGENTS.md); o contrato
técnico detalhado (manifesto, classes obrigatórias, scripts) no [README.md](README.md); a UI em
[design.md](design.md); configuração do app em [AGENT_APPS_CONFIG.md](AGENT_APPS_CONFIG.md);
workflows em [AGENT_APPS_WORKFLOWS_COMMUNICATION.md](AGENT_APPS_WORKFLOWS_COMMUNICATION.md); runtime
nativo em [HOW_TO_CREATE_GRAALVM_AGENT_APPS.md](HOW_TO_CREATE_GRAALVM_AGENT_APPS.md); app em Python em
[HOW_TO_CREATE_PYTHON_AGENT_APPS.md](HOW_TO_CREATE_PYTHON_AGENT_APPS.md).

## 1. Componentes

Um **Agent App** é um Spring Boot 3.3.2 (Java 17, Tomcat embarcado, Thymeleaf,
`spring-boot-starter-jdbc` com `JdbcTemplate` — sem JPA) empacotado como `.ispz`, rodando na JVM
(`app/plugin.jar`) ou como executável nativo GraalVM (`app/plugin`, `"runtime": "native"`,
back#1369). Um app também pode ser Python/ASGI rodado com uvicorn (`"runtime": "python"`,
back#1416; exemplo `python-demo-app/`). Não há código compartilhado entre apps: o esqueleto (`config/`, `controller/`,
`repository/`, `service/`, `scripts/`, `package-layout/`) é repetido em cada um. A **moldura da tela**
também é copiada, não importada: o kit [`app-shell/`](app-shell/) (`isp-shell.css`, `isp-shell.js`,
fontes) vai para `static/isp-shell/` de cada app e é servido pelo próprio app em
`{base_path}/assets/isp-shell/`. Atualizar o kit não muda os apps instalados: cada app leva a versão
nova na próxima release (a versão do kit fica no cabeçalho dos dois arquivos).

| App | Responsabilidade | Lê / grava | Fala com o host |
|---|---|---|---|
| `recomendador-manejo` (exemplo, aqui) | Modelos Random Forest / Gradient Tree Boost (Smile) e simulação de cenários | `gold.sugarcane_productivity` (Oracle: `<USUARIO>.GOLD_SUGARCANE_PRODUCTIVITY`) | kit de suporte (`_is/`) |

Os apps que viviam aqui foram movidos, cada um com sua arquitetura no próprio repo:

| Antes | Agora (`../apps/`) |
|---|---|
| `barry-gestor-produtor/` | `barry-gestor-produtor-agent-app` |
| `chatbot-marketing-manager/` | `chatbot-marketing-manager-agent-app` |
| `chatbot-whatsapp-manager/` | `chatbot-whatsapp-manager-agent-app` |
| `chatbot-workflow-manager/` | `chatbot-workflow-manager-agent-app` |
| `dbviewer/` | `db-viewer-agent-app` |
| `weather-hub/` | `weather-hub-agent-app` |
| `forms/` | `forms-agent-app` |
| `satellite-hub/` (2026-10-27) | `satellite-hub-agent-app` |

## 2. Ciclo de vida e requisições

```mermaid
flowchart LR
    U[Usuário] --> FE[infinitestack-front<br/>Agents → Apps, abre em aba nova]
    FE --> NG[Nginx]
    NG --> BK[infinitestack-back<br/>PluginRuntimeProxyController]
    BK -- "/api/plugins/{id}/**<br/>+ X-IS-User-Id / X-IS-Username / X-IS-Role" --> APP[Agent App<br/>127.0.0.1:porta dinâmica]
    APP -- "/api/extensions/internal/*<br/>X-IS-Plugin-Id + X-IS-Plugin-Internal-Token" --> BK
    APP -- JDBC (SPRING_DATASOURCE_*) --> DB[(Banco de destino<br/>schemas apps e gold)]
    AG[infinitestack-agent-scripts<br/>agentes batch] --> DB
    BK -- WhatsApp Baileys --> WA[WhatsApp]
```

1. **Build** (fora do IS): `scripts/build-all.sh` gera `out/<plugin_id>-<versão>.ispz` — um ZIP
   com `<plugin_id>/{plugin-manifest.json, checksums.sha256, app/plugin.jar,
   app/launch.properties, config/plugin-permissions.json, web/templates/isp-*.html, docs/}`.
2. **Instalação** (`plugininstall -path`, `POST /api/extensions/install` ou instalação de um
   agente da IS Store): `ExtensionPackageService` (back) valida manifesto, entradas obrigatórias,
   prefixo `isp-` dos templates e os digests de `checksums.sha256`; extrai em
   `etc/extensions/{pluginId}/{version}/`. O `.ispz` fica no package store
   `etc/extension-packages/` para poder ser publicado na Store (ver
   `infinitestack-infra/HOW_PUBLISH_AND_APPROVE_AGENTS.md`).
3. **Start**: `ExtensionRuntimeService` (back) roda `java -jar app/plugin.jar --server.port=<porta>`
   (ou o executável `app/plugin` no runtime nativo)
   com as env vars da seção 4 e espera `GET {base_path}/api/runtime-health` responder. Por isso o
   health check não toca no banco: um banco lento não pode derrubar o start.
4. **Requisição do usuário**: o front abre `/api/plugins/{id}/` em aba nova (cookie de sessão do app); o back autentica
   (JWT/cookie ou token de serviço `isk_`), aplica RBAC (`plugin-permissions.json`), descarta
   `Authorization`/`Cookie` e repassa com os cabeçalhos `X-IS-*` de identidade (tabela no README,
   "Chamadas de sistema").
5. **Chamadas do app ao host**: sempre para `IS_HOST_BASE_URL` (`http://127.0.0.1:<porta do back>`)
   com `X-IS-Plugin-Id` + `X-IS-Plugin-Internal-Token`. Rotas internas existentes no back
   (`src/main/java/com/scicrop/infinitestack/extensions/controller/`):

   | Rota | Uso |
   |---|---|
   | `POST /api/extensions/internal/llm/chat`, `GET .../llm/active-config` | LLM ativo do IS (workflow) |
   | `POST .../whatsapp/send`, `GET .../whatsapp/contact-status`, `POST/DELETE .../whatsapp/route`, `POST/DELETE .../whatsapp/pending-flow` | Canal WhatsApp do back (Baileys) |
   | `* .../internal/plugins/{targetPluginId}/**` | Um app chamar outro app pelo host |
   | `POST .../internal/catalog/gold` | Catalogar uma tabela gold na fonte `agente-is:<plugin_id>` |
   | `GET .../internal/directory/users`, `GET .../users/{userId}`, `GET .../groups`, `GET .../groups/{groupId}/members` | Diretório do IS, só leitura: nome e e-mail de usuários, grupos e seus membros; `users/{userId}` traz os `groupIds` (back#1253; primeiro uso: `forms-agent-app`) |
   | `GET .../internal/workflows/projects/{projectId}/workflows`, `POST .../workflows/{workflow}/runs`, `GET .../runs/{triggerId}`, `GET .../runs/{triggerId}/output`, `POST .../runs/{triggerId}/stop` | Iniciar (com `params` mesclados no `--context` só naquela execução), acompanhar, ler o log e parar um workflow liberado ao app em `/opt/infinitestack/etc/<plugin_id>-workflows.json` (back#1280; hoje usado pelo `satellite-hub`; guia em AGENT_APPS_WORKFLOWS_COMMUNICATION.md) |

6. **Mensagens de WhatsApp que entram**: o back (`BaileysService`, `WhatsappRouteService`) decide
   o destino; se a rota é um fluxo, chama `chatbot-workflow-manager` em `/api/chat/resume`
   (`PluginWorkflowAskService`) e grava a transcrição em `chatbot-whatsapp-manager`
   `/api/transcript` (`WhatsappTranscriptRelay`).

## 3. Modelo de dados

- O app **não tem banco próprio**: usa o banco de destino do cliente com as credenciais do host.
- Estado do app: schema `apps` (configurável por `infinitestack.app.schema` / `IS_APP_SCHEMA`
  nos apps que têm `repository/AppSchema.java`), tabelas `apps.<plugin_id_snake>_<tabela>`,
  criadas no start por `repository/SchemaInitializer.java` com `CREATE SCHEMA IF NOT EXISTS` e
  `CREATE TABLE IF NOT EXISTS` qualificados. Não há ferramenta de migração (Flyway/Liquibase):
  evolução de schema é DDL idempotente no próprio initializer.
- Dado de negócio para o catálogo: schema `gold`, declarado em `gold_tables` no manifesto ou
  registrado por `POST /api/extensions/internal/catalog/gold`. Publicação na Data Library e nas
  Integrações/MCP declarada em `data_library` e `integrations` no manifesto (infinitestack-back#1454). Muitas golds lidas pelos apps
  (`weather-hub`, `recomendador-manejo`) são **escritas por agentes** do
  `infinitestack-agent-scripts` (`current-weather`, `forecast-weather`).

## 4. Runtime: env vars injetadas pelo host

Definidas em `ExtensionRuntimeService` do back:

| Variável | Conteúdo |
|---|---|
| `IS_PLUGIN_ID`, `IS_PLUGIN_BASE_PATH`, `IS_PLUGIN_INSTALL_PATH` | identidade, prefixo de rota e diretório de instalação |
| `IS_HOST_BASE_URL`, `IS_PLUGIN_INTERNAL_TOKEN` | volta ao host para as rotas internas |
| `IS_DESTINATION_DB` | tipo do banco do host: `postgres` (padrão) ou `oracle` |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | credenciais do Postgres; sobrescrevem `spring.datasource.*` |
| `ORACLE_DATASOURCE_URL`, `ORACLE_DATASOURCE_USERNAME`, `ORACLE_DATASOURCE_PASSWORD` | credenciais do Oracle (vazias quando o destino é Postgres); o usuário é o schema da gold (`<USUARIO>.GOLD_X`) |
| `IS_ACTIVE_LLM_PROVIDER`, `IS_ACTIVE_LLM_MODEL`, `IS_ACTIVE_LLM_CREDENTIAL_KEY` | LLM ativo (vazios se não houver) |

Variáveis específicas de app (todas com default em `application.properties`): `IS_APP_SCHEMA`,
`IS_HOST_API_PATH`. Parâmetros próprios do app não são env vars: ficam no documento de
configuração (`config/app-config*.json` + `/opt/infinitestack/etc/data/<plugin_id>.config.json`,
ver AGENT_APPS_CONFIG.md).

## 5. Dependências com outros repositórios

| Repo | Relação |
|---|---|
| `infinitestack-back` | Host: valida/instala/sobe/proxeia (`com.scicrop.infinitestack.extensions`), rotas internas, CLI (`plugininstall`, `lsplugin`, `uninstallplugin`), WhatsApp. Também tem um template de scaffold em `src/main/resources/agent-app-template/` (`AgentAppRepositoryScaffoldingService`). |
| `infinitestack-front` | Lista os apps instalados em *Agents → Apps* e abre cada um em aba nova (`openPluginInNewTab`). |
| `infinitestack-auth` (hub / IS Store) | Guarda `.ispz` como artefato `ISPZ` de um agente publicado (`store/models.py`). |
| `infinitestack-infra` | Docs de operação: `HOW_PUBLISH_AND_APPROVE_AGENTS.md`, `HOW_REGISTER_GOLD_TABLES.md`, `AGENT_APP_DEFINITIONS.md`; `data/categories.json` (slugs da ontologia de colunas). |
| `infinitestack-agent-scripts` | Agentes que alimentam as golds lidas pelos apps. |
| `infinitestack-python-lib` | `register_gold_table(..., app_id="<plugin_id>")` usado por agentes que gravam dado de um app. |

## 6. Decisões e trade-offs

- **Processo isolado por app**, não plugin carregado no back: um app pode quebrar ou ter
  dependências próprias sem afetar o host; o custo é uma JVM por app e uma porta por processo.
- **Host faz auth, RBAC e datasource** (`requires_host_*`, `allows_own_* = false`): nenhum app
  guarda usuário nem conexão própria; o app confia nos cabeçalhos do proxy. O back fala com ele
  em `127.0.0.1:<porta>`; os apps não fixam `server.address`, então isolar a porta é papel da
  rede do contêiner/host.
- **Assets locais e Thymeleaf obrigatórios** (`local_assets_only`, `thymeleaf` validados pelo
  back): o app roda em ambientes de cliente sem internet garantida.
- **Schema `apps` + prefixo por app, com nomes qualificados** em vez de `search_path`: evita
  colisão silenciosa entre apps e com tabelas do cliente (motivação completa no README).
- **Um repo por app, sem POM pai**: cada app versiona e empacota sozinho; o custo é código de
  infraestrutura duplicado (configs, controllers obrigatórios, scripts) que precisa ser alterado
  app a app. O contrato comum vive só aqui.
- **Checksums no pacote**: integridade verificada na instalação; qualquer arquivo novo no pacote
  precisa entrar no `step2-stage-package.sh`.

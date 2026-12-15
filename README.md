# InfiniteStack Agent Apps

Documentação oficial para criação de **Agent Apps** — aplicações Spring Boot que rodam como processos isolados dentro do ecossistema InfiniteStack (IS), acessíveis diretamente pelo frontend do IS sem qualquer configuração extra de rede ou autenticação.

---

## Conceito

Um Agent App é uma aplicação Spring Boot empacotada no formato `.ispz` que o IS instala, inicializa e proxeia automaticamente. Do ponto de vista do usuário final, o app aparece na seção **Agents → Apps** do IS e abre em aba nova, como um painel web na rota do próprio app.

```
Usuário → Frontend IS → Nginx → Backend IS (proxy) → Agent App (processo isolado)
```

O host IS é responsável por:

- Validar o pacote `.ispz` e sua integridade (checksums SHA-256)
- Alocar uma porta dinâmica e iniciar o JAR como subprocesso
- Injetar credenciais de banco e tokens via variáveis de ambiente
- Autenticar e autorizar o usuário antes de fazer o proxy da requisição
- Abrir o app a partir do frontend, em aba nova, na rota `/api/plugins/{pluginId}/`
- Atender o suporte do app no prefixo reservado `/api/plugins/{pluginId}/_is/` (ver [Suporte](#suporte-kit-e-isp-supporthtml))

O Agent App **não** gerencia autenticação, não acessa o banco de dados do IS diretamente e não abre porta pública — tudo passa pelo host.

> **Onde criar um app novo:** em repositório próprio, em `apps/<nome>/` no workspace (`github.com/scicrop-dev/<nome>`), seguindo este README e o [design.md](design.md). Este repositório guarda o contrato e o app de exemplo. Ver [Apps neste repositório](#apps-neste-repositório).

> **Design e UX:** este README cobre o contrato técnico (empacotamento, manifest, datasource, build). Para a identidade visual e o padrão de interface que tornam um app coeso com o IS, veja **[design.md](design.md)**.

---

## Apps neste repositório

Este repositório guarda o **contrato** de um Agent App (este README, o [design.md](design.md) e os
guias abaixo) e um app de exemplo, [`recomendador-manejo/`](recomendador-manejo/) (modelos
preditivos de produtividade de cana e simulação de cenários). Os apps em produção são repositórios
próprios em `apps/<nome>/` no workspace (remote `scicrop-dev/<nome>`), todos seguindo este contrato:
os que viviam aqui (barry, chatbots, dbviewer, weather-hub, forms) saíram em 2026-11-26, e o
Satellite Hub em 2026-10-27 ([`scicrop-dev/satellite-hub-agent-app`](https://github.com/scicrop-dev/satellite-hub-agent-app)).

| Guia | Assunto |
|------|---------|
| [AGENT_APPS_CONFIG.md](AGENT_APPS_CONFIG.md) | Configuração do app em JSON com schema, sobrescrita por instância e tela de Configurações |
| [AGENT_APPS_WORKFLOWS_COMMUNICATION.md](AGENT_APPS_WORKFLOWS_COMMUNICATION.md) | Disparar, acompanhar e parar workflows do IS a partir do app |
| [HOW_TO_CREATE_GRAALVM_AGENT_APPS.md](HOW_TO_CREATE_GRAALVM_AGENT_APPS.md) | App novo como executável nativo (GraalVM) |
| [HOW_TO_PORT_TO_GRAALVM_AGENT_APPS.md](HOW_TO_PORT_TO_GRAALVM_AGENT_APPS.md) | Portar um app JVM para nativo |

### Quickstart

Requisitos: JDK 17, Maven (`mvn` no PATH), `zip` e `sha256sum`.

```bash
cd recomendador-manejo      # ou apps/<nome> no workspace
mvn test                    # testes unitários (sem banco), nos apps que têm src/test
mvn spring-boot:run         # local em http://localhost:8080/api/plugins/recomendador-manejo/ (Postgres em localhost:5432)
./scripts/build-all.sh      # gera out/recomendador-manejo-<versão>.ispz
```

Gere o `.ispz` que vai para produção a partir da `main` atualizada.

### Documentação para quem desenvolve

- **[AGENTS.md](AGENTS.md)** — comandos, mapa de onde mexer, convenções e armadilhas (para pessoas e agentes de IA).
- **[ARCHITECTURE.md](ARCHITECTURE.md)** — componentes, ciclo de vida no host, rotas internas, modelo de dados e dependências com os outros repositórios.
- **[design.md](design.md)** — identidade visual dos apps.

---

## Estrutura do projeto

```
meu-agent-app/
├── pom.xml
├── plugin-manifest.json              ← metadados do plugin (versionado junto do fonte)
├── package-layout/
│   └── meu-agent-plugin/             ← layout exato do pacote .ispz
│       ├── plugin-manifest.json      ← cópia do manifest para o pacote
│       ├── checksums.sha256          ← gerado automaticamente no step2
│       ├── app/
│       │   ├── plugin.jar            ← preenchido no step2 (não commitar)
│       │   └── launch.properties     ← declarações de bootstrap do plugin
│       ├── config/
│       │   └── plugin-permissions.json
│       ├── web/
│       │   └── templates/
│       │       ├── isp-index.html    ← obrigatório
│       │       ├── isp-status.html   ← obrigatório
│       │       └── isp-support.html  ← obrigatório em app novo (suporte)
│       └── docs/
│           └── README.txt
├── scripts/
│   ├── build-all.sh
│   ├── step1-build-jar.sh
│   ├── step2-stage-package.sh
│   └── step3-create-ispz.sh
├── out/                              ← arquivo .ispz gerado (gitignore)
└── src/
    └── main/
        ├── java/com/infinitestack/agent/app/
        │   ├── Application.java
        │   ├── ServletInitializer.java
        │   ├── config/
        │   │   ├── PluginDataSourceConfig.java
        │   │   └── PluginWebConfig.java
        │   └── controller/
        │       ├── PluginRuntimeController.java  ← obrigatório
        │       └── AgentPanelController.java      ← obrigatório
        └── resources/
            ├── application.properties
            ├── static/                            ← assets JS/CSS (opcional)
            └── templates/
                ├── isp-index.html
                └── isp-status.html
```

---

## `pom.xml`

```xml
<groupId>com.infinitestack</groupId>
<artifactId>meu-agent-app</artifactId>
<version>1.0.0</version>
<packaging>jar</packaging>

<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.3.2</version>
</parent>

<properties>
    <java.version>17</java.version>
</properties>

<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-thymeleaf</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-jdbc</artifactId>
    </dependency>
    <!-- adicione o driver do banco do cliente conforme supported_destination_databases -->
    <dependency>
        <groupId>org.postgresql</groupId>
        <artifactId>postgresql</artifactId>
    </dependency>
    <!-- para Oracle: -->
    <!-- <dependency>
        <groupId>com.oracle.database.jdbc</groupId>
        <artifactId>ojdbc11</artifactId>
        <version>23.7.0.25.01</version>
    </dependency> -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-tomcat</artifactId>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
        </plugin>
    </plugins>
</build>
```

---

## `plugin-manifest.json`

Arquivo raiz que o IS lê para identificar e validar o plugin. Deve existir tanto na raiz do projeto (para versionamento) quanto dentro do `package-layout`.

```json
{
  "plugin_id": "meu-agent-plugin",
  "name": "Meu Agent App",
  "version": "1.0.0",
  "description": "Descrição do que este app faz.",
  "entrypoint": "com.infinitestack.agent.app.Application",
  "base_path": "/api/plugins/meu-agent",
  "supported_destination_databases": ["postgres"],
  "requires_host_authentication": true,
  "requires_host_authorization": true,
  "requires_host_datasource": true,
  "allows_own_user_store": false,
  "allows_own_datasource": false,
  "accepts_service_tokens": false,
  "gold_tables": [],
  "web": {
    "templates_path": "templates",
    "static_path": "static",
    "thymeleaf": true,
    "local_assets_only": true
  }
}
```

| Campo | Obrigatório | Descrição |
|-------|-------------|-----------|
| `plugin_id` | sim | Identificador único. Usado como chave na instalação. |
| `version` | sim | Semver. Usado no nome do arquivo `.ispz`. |
| `entrypoint` | sim | Classe `main` do Spring Boot. |
| `base_path` | sim | Prefixo de rota no qual o IS proxeia o app. Deve ser `/api/plugins/{slug}`. |
| `supported_destination_databases` | sim | Lista de bancos aceitos: `"postgres"` e/ou `"oracle"` (os únicos que o host aceita). Precisa incluir o banco do host IS, senão a instalação é recusada. |
| `requires_host_authentication` | sim | **Sempre `true`**. O IS valida o JWT antes de proxear. |
| `requires_host_authorization` | sim | **Sempre `true`**. O IS aplica RBAC. |
| `requires_host_datasource` | sim | **Sempre `true`**. As credenciais do banco vêm do IS. |
| `allows_own_user_store` | sim | **Sempre `false`**. O app não mantém usuários próprios. |
| `allows_own_datasource` | sim | **Sempre `false`**. O app não define conexão própria. |
| `web` | sim | Objeto obrigatório. |
| `web.thymeleaf` | sim | **Sempre `true`**. O host só aceita apps com UI Thymeleaf. |
| `web.local_assets_only` | sim | **Sempre `true`**. Proíbe CDNs externos; todos os assets devem estar em `classpath:/static/`. |
| `accepts_service_tokens` | não | Padrão `false`. `true` deixa sistemas externos chamarem a API do app com um token de serviço do IS (`isk_`). Ver [Chamadas de sistema](#chamadas-de-sistema-tokens-de-serviço). |
| `gold_tables` | não | Tabelas **gold** que o app cria e que devem ser catalogadas na fonte `agente-is` do app. Ver [Tabelas gold do app](#tabelas-gold-do-app-catálogo). |
| `data_library` | não | Colunas das golds do app publicadas como itens da Data Library: `[{"table", "columns": []}]`. Ver [Publicar na Data Library e no MCP](#publicar-na-data-library-e-no-mcp). |
| `integrations` | não | API Integrations (REST e tool MCP) sobre essas colunas: `[{"slug", "table", "columns", "filterable_columns", "description", "mcp"}]`. Ver [Publicar na Data Library e no MCP](#publicar-na-data-library-e-no-mcp). |
| `skillslab_packages` | não | Pastas em `scripts/` do projeto com o pacote do Skills Lab que o app traz (`["car-ingest"]`). Com a liberação do `appworkflows`, deixa o app ver e mudar os agendamentos do workflow que roda só esses scripts. Ver [AGENT_APPS_WORKFLOWS_COMMUNICATION.md](AGENT_APPS_WORKFLOWS_COMMUNICATION.md#11-agendamentos-e-configurações-do-próprio-workflow). |
| `workflow_settings` | não | Chaves da entrada do primeiro bloco executável desse workflow que o app pode ler e gravar (chegam ao `--context` do script). Exige `skillslab_packages`. |

### Chamadas de sistema (tokens de serviço)

Um ADMIN do IS pode criar um **token de serviço** (`isk_...`) com escopo em agent apps
(infinitestack-back#1155, M5). O IS só repassa a chamada ao app quando:

1. o manifesto instalado declara `"accepts_service_tokens": true`; e
2. o `plugin_id` do app está no escopo do token.

Fora disso, o IS responde `403` e a chamada nem chega ao app. App que não declara o campo nunca
recebe chamada de sistema.

O app nunca vê o token, porque o IS descarta `Authorization` e `Cookie` no repasse. A identidade
chega nos cabeçalhos:

| Cabeçalho | Usuário (JWT/cookie) | Token de serviço |
|---|---|---|
| `X-IS-Principal-Type` | `user` | `service` |
| `X-IS-User-Id` | id do usuário | `svc:<id do token>` |
| `X-IS-Username` | id do usuário | nome do token |
| `X-IS-Role` | `ADMIN`, `SCICROP` ou `USER` | `SERVICE` |

`X-IS-Username` traz o id, não o nome de exibição. Para mostrar o nome de alguém ou saber de que
grupos a pessoa faz parte, consulte o diretório do IS pela rota interna
`GET {IS_HOST_BASE_URL}/api/extensions/internal/directory/users/{userId}` (com `X-IS-Plugin-Id`
e `X-IS-Plugin-Internal-Token`); a lista completa está em `ARCHITECTURE.md`, item 5.

O token passa em qualquer método HTTP. Quem decide o que um sistema pode fazer é o app: confira
`X-IS-Principal-Type` antes de qualquer ação que só faça sentido com uma pessoa (tela,
aprovação, dados pessoais), e responda `403` ao que não for para sistema.

### Tabelas gold do app (catálogo)

As tabelas de funcionamento do app vivem em `apps` (ver [Banco de dados](#banco-de-dados--nomenclatura-obrigatória))
e **não** vão para o catálogo. Quando o app produz **dado de negócio** que deve aparecer no Catalog
Explorer, na Data Library, nas Integrações e no MCP, ele grava numa tabela **gold** e a cataloga.

**Só vai para `gold` o que deve ser catalogado** — o dado que a Data Library, as Integrações e o
MCP consomem. Estado do app (filas, jobs, vínculos, configurações de exibição) fica em `apps`, mesmo
quando é um agente quem escreve a tabela. Exemplo: no satellite-hub (`satellite-hub-agent-app`), `areas`,
`analytics_indices` e `analytics_values` estão em `gold`; cenas, jobs, pedidos e paletas, em `apps`.
Um agente que grava dado do app cataloga na fonte do app com
`register_gold_table(..., app_id="<plugin_id>")` (lib >= 0.4.1).

Toda gold de um app é catalogada numa **fonte própria do tipo `agente-is`**, com id
`agente-is:<plugin_id>` e o nome do app, criada pelo IS no primeiro registro (infinitestack-back#1158).
O app nunca escolhe a fonte, e nunca edita o `catalogExplorer.json`.

Há dois jeitos de registrar, e eles se combinam:

**1. Declarar no manifesto.** Sem código:

```json
"gold_tables": ["satellite_hub_analytics_values"]
```

Na instalação e a cada start do runtime, o IS cataloga as tabelas declaradas que **já existem**
fisicamente. A que ainda não existe é ignorada com log e entra no próximo start.

**2. Chamar a API interna**, por exemplo logo depois de criar a tabela, ou para mandar a ontologia
das colunas:

```
POST {IS_HOST_BASE_URL}/api/extensions/internal/catalog/gold
X-IS-Plugin-Id: {IS_PLUGIN_ID}
X-IS-Plugin-Internal-Token: {IS_PLUGIN_INTERNAL_TOKEN}
Content-Type: application/json

{
  "table": "satellite_hub_analytics_values",
  "columns_metadata": {
    "mean": { "description": "Média do índice na área", "data_nature": "continuous" }
  }
}
```

| Resposta | Quando |
|---|---|
| `200` | Registrada. Corpo: `sourceId`, `table`, `columns`, `created`, `sourceCreated`, `movedFrom`, `warnings` e, com `columns_metadata`, `catalogColumns`. |
| `207` | Registrada, mas parte da ontologia das colunas falhou (`catalogColumns` diz qual e por quê). |
| `400` | Schema diferente de gold, ou `columns_metadata` recusado (a tabela fica registrada sem ele). |
| `403` | Header de outro app ou token inválido: um app só registra na **própria** fonte. |
| `404` | A tabela não existe no destino. Crie antes de registrar. |

- `table` é o **nome lógico** (`gold.x` ou `x`). No Oracle a gold é `<USUARIO>.GOLD_X` (o tier é
  prefixo do nome), mas registra-se `x`.
- `columns_metadata` usa os campos do editor de colunas do Catalog Explorer (`categoryId`,
  `subcategoryId`, `unit`, `description`, `periodicity`, `espacialidade`, `data_nature`), com slugs
  de `data/categories.json` do infra.
- Registrar de novo é idempotente: atualiza as colunas e mantém os ids e a ontologia já gravados.
- Desinstalar a última versão do app **inativa** a fonte, sem apagar dados. Reinstalar a reativa.

Guia completo, com o lado dos scripts de agente: `HOW_REGISTER_GOLD_TABLES.md` do infinitestack-infra.

### Publicar na Data Library e no MCP

Depois de catalogada, uma gold só é consumida pelo Insights, pelas Integrações e pelo MCP se suas
colunas estiverem publicadas na Data Library e numa API Integration. O app declara isso no manifesto,
e o IS aplica (infinitestack-back#1454):

```json
"gold_tables": ["car_agent_app_imovel_vigente"],
"data_library": [
  { "table": "car_agent_app_imovel_vigente",
    "columns": ["cod_imovel", "uf", "cod_municipio", "ind_status", "geom"] }
],
"integrations": [
  { "slug": "car-imoveis",
    "table": "car_agent_app_imovel_vigente",
    "columns": ["cod_imovel", "uf", "ind_status", "geom"],
    "filterable_columns": ["uf", "cod_municipio", "ind_status"],
    "description": "Texto que o modelo lê para decidir quando e como usar a tool.",
    "mcp": true }
]
```

- `table` precisa estar em `gold_tables`. `columns` e `filterable_columns` da integração precisam
  estar publicadas pela entrada de `data_library` da mesma tabela. `description` é obrigatória.
  O IS recusa a instalação de um manifesto que quebre essas regras.
- Coluna usada como filtro precisa de ontologia (`categoryId`/`subcategoryId` em `columns_metadata`
  no registro da tabela); sem ela, a integração fica pendente com o motivo.
- **Quem acessa não vem do pacote.** Nada é criado até um ADMIN liberar os grupos:
  `appdata -app <plugin_id> -groups <g1,g2> -confirm`. `appdata -app <plugin_id>` mostra o que foi
  declarado, criado e pulado, e por quê.
- O IS aplica a declaração a cada start do app e a cada registro de gold do app (inclusive a
  catalogação das colunas). O manifesto vence: edição manual num objeto do app volta ao declarado.
  Um `slug` já usado por integração que o app não criou é pulado, nunca assumido.
- Versão nova sem um objeto remove o objeto; desinstalar remove integrações e itens do app (os
  dados no banco ficam).

Contrato completo: `AGENT_APP_DEFINITIONS.md` do infinitestack-infra, "Publicar na Data Library e no MCP".

---

## `config/plugin-permissions.json`

Define quais roles do IS podem acessar o app.

```json
{
  "allowed_roles": ["ADMIN", "SCICROP", "USER"],
  "inherits_host_authorization": true,
  "manages_own_roles": false,
  "manages_own_permissions": false
}
```

---

## `app/launch.properties`

Propriedades de bootstrap lidas pelo IS antes de iniciar o processo.

```properties
plugin.entrypoint=com.infinitestack.agent.app.Application
plugin.base-path=/api/plugins/meu-agent
plugin.requires-host-bridge=true
plugin.requires-host-authentication=true
plugin.requires-host-authorization=true
plugin.requires-host-datasource=true
```

---

## `application.properties`

O IS injeta as variáveis de ambiente listadas abaixo. Use `${VAR:default}` para ter fallback útil em desenvolvimento local.

```properties
spring.application.name=meu-agent-plugin
spring.thymeleaf.cache=false

# Injetado pelo IS — prefixo de todas as rotas do app
infinitestack.plugin.base-path=${IS_PLUGIN_BASE_PATH:/api/plugins/meu-agent}
infinitestack.plugin.assets-path=${infinitestack.plugin.base-path}/assets

# Diretório de dados persistentes do plugin (dentro do install path)
infinitestack.plugin.data-root=${IS_PLUGIN_INSTALL_PATH:./data}

# Banco de dados do cliente (conforme supported_destination_databases)
infinitestack.destination.db=${IS_DESTINATION_DB:postgres}

# Credenciais PostgreSQL injetadas pelo IS
spring.datasource.url=${IS_DATASOURCE_URL:jdbc:postgresql://localhost:5432/postgres}
spring.datasource.username=${IS_DATASOURCE_USERNAME:postgres}
spring.datasource.password=${IS_DATASOURCE_PASSWORD:}

# Credenciais Oracle (quando supported_destination_databases inclui oracle), injetadas pelo IS
# como ORACLE_DATASOURCE_*. O usuário também é o schema da gold no Oracle.
oracle.datasource.url=${ORACLE_DATASOURCE_URL:}
oracle.datasource.username=${ORACLE_DATASOURCE_USERNAME:}
oracle.datasource.password=${ORACLE_DATASOURCE_PASSWORD:}

# Comunicação de volta ao host IS (para chamar APIs internas)
infinitestack.host.base-url=${IS_HOST_BASE_URL:http://127.0.0.1:8081}
infinitestack.plugin.internal-token=${IS_PLUGIN_INTERNAL_TOKEN:}
infinitestack.plugin.runtime-id=${IS_PLUGIN_ID:meu-agent-plugin}

# LLM ativo configurado no IS
infinitestack.active-llm.provider=${IS_ACTIVE_LLM_PROVIDER:}
infinitestack.active-llm.model=${IS_ACTIVE_LLM_MODEL:o4-mini}
infinitestack.active-llm.credential-key=${IS_ACTIVE_LLM_CREDENTIAL_KEY:}
```

### Variáveis de ambiente injetadas pelo IS

| Variável | Descrição |
|----------|-----------|
| `IS_PLUGIN_BASE_PATH` | Prefixo de rota, ex.: `/api/plugins/meu-agent` |
| `IS_PLUGIN_INSTALL_PATH` | Diretório de instalação do plugin no servidor |
| `IS_PLUGIN_ID` | `plugin_id` do manifest |
| `IS_PLUGIN_INTERNAL_TOKEN` | Token para o app chamar APIs internas do IS |
| `IS_DESTINATION_DB` | Tipo de banco do host: `postgres` (padrão) ou `oracle` |
| `IS_DATASOURCE_URL` | JDBC URL do banco de destino |
| `IS_DATASOURCE_USERNAME` | Usuário do banco |
| `IS_DATASOURCE_PASSWORD` | Senha do banco |
| `ORACLE_DATASOURCE_URL`, `ORACLE_DATASOURCE_USERNAME`, `ORACLE_DATASOURCE_PASSWORD` | Credenciais do destino Oracle (vazias quando o host é Postgres). O usuário é o schema da gold |
| `IS_HOST_BASE_URL` | URL interna do backend IS |
| `IS_ACTIVE_LLM_PROVIDER` | Provedor LLM ativo (ex.: `openai`) |
| `IS_ACTIVE_LLM_MODEL` | Modelo LLM ativo (ex.: `o4-mini`) |
| `IS_ACTIVE_LLM_CREDENTIAL_KEY` | Chave de API do LLM |

---

## Classes Java obrigatórias

### `Application.java`

```java
package com.infinitestack.agent.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

### `ServletInitializer.java`

```java
package com.infinitestack.agent.app;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

public class ServletInitializer extends SpringBootServletInitializer {
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(Application.class);
    }
}
```

### `PluginRuntimeController.java` — obrigatório

O IS chama `GET {base_path}/api/runtime-health` para verificar se o processo está vivo.

```java
package com.infinitestack.agent.app.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${infinitestack.plugin.base-path:/api/plugins/meu-agent}/api")
public class PluginRuntimeController {

    @GetMapping("/runtime-health")
    public String runtimeHealth() {
        return "ok";
    }
}
```

### `AgentPanelController.java` — obrigatório

Expõe a UI do app. O IS abre `GET {base_path}/` em aba nova; `GET {base_path}/support` é a página de suporte.

```java
package com.infinitestack.agent.app.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("${infinitestack.plugin.base-path:/api/plugins/meu-agent}")
public class AgentPanelController {

    @Value("${infinitestack.plugin.base-path:/api/plugins/meu-agent}")
    private String pluginBasePath;

    @Value("${infinitestack.plugin.assets-path:${infinitestack.plugin.base-path}/assets}")
    private String pluginAssetsPath;

    @GetMapping
    public String index(Model model) {
        populateModel(model);
        return "isp-index";
    }

    @GetMapping("/status")
    public String status(Model model, HttpServletRequest request) {
        populateModel(model);
        model.addAttribute("pluginStatus", "healthy");
        model.addAttribute("pluginPath", request.getRequestURI());
        return "isp-status";
    }

    @GetMapping("/support")
    public String support(Model model) {
        populateModel(model);
        return "isp-support";
    }

    private void populateModel(Model model) {
        model.addAttribute("pluginBasePath", pluginBasePath);
        model.addAttribute("pluginAssetsPath", pluginAssetsPath);
    }
}
```

### `PluginDataSourceConfig.java`

Constrói o `DataSource` a partir das variáveis de ambiente injetadas. Adapte os casos conforme os bancos que o app suporta.

> O host manda `IS_DESTINATION_DB=postgres` ou `oracle` (não `postgresql`) e injeta as duas
> credenciais: `SPRING_DATASOURCE_*` e `ORACLE_DATASOURCE_*` (vazias quando não é o destino). O app
> usa só as do banco escolhido. Referência funcionando nos dois bancos: `recomendador-manejo/`
> (`config/DestinationDbProperties.java` + `config/PluginDataSourceConfig.java`), back#1410.
>
> Para o mesmo SQL rodar nos dois bancos:
> - **Nome da gold**: `gold.x` no Postgres, `<USUARIO>.GOLD_X` no Oracle (não há schema por tier; o
>   tier é prefixo no schema do usuário, regra do `CatalogDestinationNaming` do back).
> - **Números**: o Oracle devolve `BigDecimal` para `FLOAT`/`NUMBER`. Leia como `Number`, nunca com
>   cast `(Double)`.
> - **Datas**: tabela criada pelo SQLAlchemy (agentes) tem `DATE` no Oracle, sem fuso. Leia com
>   `rs.getTimestamp(col, Calendar UTC)`, senão a data desloca pelo fuso da JVM.
> - **Identificadores**: sem aspas o Oracle sobe para maiúsculas; com aspas, use a caixa gravada.

```java
package com.infinitestack.agent.app.config;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Configuration
public class PluginDataSourceConfig {

    @Bean
    @Primary
    public DataSource pluginDataSource(
        @Value("${infinitestack.destination.db:postgres}") String destinationDb,
        @Value("${spring.datasource.url:}") String pgUrl,
        @Value("${spring.datasource.username:}") String pgUser,
        @Value("${spring.datasource.password:}") String pgPass,
        @Value("${oracle.datasource.url:}") String oraUrl,
        @Value("${oracle.datasource.username:}") String oraUser,
        @Value("${oracle.datasource.password:}") String oraPass
    ) {
        DriverManagerDataSource ds = new DriverManagerDataSource();

        switch (destinationDb.toLowerCase()) {
            case "postgres", "postgresql" -> {
                ds.setDriverClassName("org.postgresql.Driver");
                ds.setUrl(pgUrl);
                ds.setUsername(pgUser);
                ds.setPassword(pgPass);
            }
            case "oracle" -> {
                ds.setDriverClassName("oracle.jdbc.OracleDriver");
                ds.setUrl(oraUrl);
                ds.setUsername(oraUser);
                ds.setPassword(oraPass);
            }
            default -> throw new IllegalStateException("Unsupported destination db: " + destinationDb);
        }

        return ds;
    }
}
```

### `PluginWebConfig.java`

Mapeia os assets estáticos no caminho correto do plugin.

```java
package com.infinitestack.agent.app.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class PluginWebConfig implements WebMvcConfigurer {

    @Value("${infinitestack.plugin.base-path:/api/plugins/meu-agent}")
    private String pluginBasePath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(pluginBasePath + "/assets/**")
                .addResourceLocations("classpath:/static/");
    }
}
```

---

## Banco de dados — nomenclatura obrigatória

Duas regras, e as duas são obrigatórias.

### 1. Tudo vive no schema `apps`

**Todo Agent App cria suas tabelas no schema `apps`**, nunca em `public`. O schema é criado pelo
próprio app, na primeira instrução do seu DDL:

```sql
CREATE SCHEMA IF NOT EXISTS apps;
```

E toda instrução seguinte é **qualificada explicitamente** — `apps.minha_tabela`, não
`minha_tabela` confiando no `search_path`.

> **Por que qualificar em vez de configurar o `search_path` da conexão.** Ficaria mais limpo, mas
> não é determinístico: o Postgres aceita um `search_path` apontando para um schema que ainda não
> existe e silenciosamente cai para o próximo. Entre o pool abrir a primeira conexão e o schema ser
> criado, um `CREATE TABLE` cairia em `public` — e nada reportaria isso.

O nome do schema é configurável (`infinitestack.app.schema`, default `apps`) para o caso de um DBA
já ter provisionado outro. O app valida que o valor é um identificador simples antes de colocá-lo
no DDL: é configuração, mas ainda é SQL.

### 2. Toda tabela começa com o `plugin_id`

Dentro de `apps`, **cada tabela é prefixada com o `plugin_id`** convertido para snake_case:

```
apps.<plugin_id em snake_case>_<nome da tabela>
```

| `plugin_id` | Tabela | Nome obrigatório |
|---|---|---|
| `chatbot-workflow-manager` | conversas | `apps.chatbot_workflow_manager_conversation` |
| `chatbot-whatsapp-manager` | mensagens | `apps.chatbot_whatsapp_manager_message` |
| `recomendador-manejo` | simulações | `apps.recomendador_manejo_simulation` |

O mesmo vale para **índices**, com o prefixo depois do `idx_`:

```sql
CREATE INDEX IF NOT EXISTS idx_chatbot_whatsapp_manager_message_jid
    ON apps.chatbot_whatsapp_manager_message (jid, happened_at);
```

### Por que as regras existem

Um Agent App **não tem banco próprio**: ele grava no banco de destino do cliente, o mesmo onde
estão as tabelas de negócio dele e as de todos os outros apps instalados.

O **schema separado** faz de "tudo que os apps criaram" uma coisa só, endereçável: dá para conceder
ou revogar de uma vez, aparece separado num dump, e ninguém confunde com tabela de negócio. Sem ele,
as tabelas dos apps ficam espalhadas no meio do que o cliente possui.

O **prefixo por app** resolve o que o schema sozinho não resolve — de qual app é cada tabela. Sem
ele, três coisas ruins acontecem, e nenhuma dá erro na hora:

1. **Colisão silenciosa.** Dois apps que criem `conversation` com `CREATE TABLE IF NOT EXISTS`
   passam a compartilhar a mesma tabela sem nenhum aviso — o segundo simplesmente encontra a tabela
   já existente, com o schema errado, e só falha quando insere.
2. **Colisão com o cliente.** `message`, `event`, `document` são nomes que uma empresa
   provavelmente já usa. O app não pode reivindicá-los.
3. **Ninguém sabe de quem é.** Ao desinstalar um app, ou ao investigar o que ocupa espaço no banco,
   o prefixo é a única coisa que diz qual app é dono de qual tabela.

O nome fica longo, e isso é aceitável: essas tabelas são lidas por código e por quem opera o banco,
não digitadas o tempo todo.

> **Atenção ao nome das variáveis.** O host injeta `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`
> e `SPRING_DATASOURCE_PASSWORD` (e, para Oracle, `ORACLE_DATASOURCE_*`) — não `IS_DATASOURCE_*`. Elas chegam como variáveis de ambiente e,
> por terem precedência sobre o `application.properties`, sobrescrevem `spring.datasource.*`
> diretamente. O `${IS_DATASOURCE_URL:...}` que aparece nos exemplos serve apenas de default para
> desenvolvimento local.

---

## Templates Thymeleaf

**Regra:** todos os templates devem ter nome começando com `isp-`. Qualquer template sem esse prefixo não é carregado pelo IS.

Templates ficam em `src/main/resources/templates/`.

### `isp-index.html` — obrigatório

Ponto de entrada do app. O IS abre esta página em aba nova.

```html
<!DOCTYPE html>
<html lang="pt-BR" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Meu Agent App</title>
    <script th:src="@{${pluginBasePath} + '/_is/support-kit.js'}" defer></script>
    <link rel="stylesheet" th:href="@{${pluginAssetsPath} + '/css/app.css'}">
</head>
<body>
    <h1>Meu Agent App</h1>
    <script th:src="@{${pluginAssetsPath} + '/js/app.js'}"></script>
</body>
</html>
```

### `isp-status.html` — obrigatório

```html
<!DOCTYPE html>
<html lang="pt-BR" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title>Status</title>
    <script th:src="@{${pluginBasePath} + '/_is/support-kit.js'}" defer></script>
</head>
<body>
    <p>Status: <span th:text="${pluginStatus}">unknown</span></p>
    <p>Path: <span th:text="${pluginPath}">-</span></p>
</body>
</html>
```

### `isp-support.html` — obrigatório em app novo

Página de revisão e envio do chamado de suporte, servida em `GET {base_path}/support`. Ver
[Suporte: kit e `isp-support.html`](#suporte-kit-e-isp-supporthtml). O template gerado pelo IS
(`infinitestack-back`, `src/main/resources/agent-app-template/src/main/resources/templates/isp-support.html`)
é a versão de referência; o mínimo é:

```html
<!DOCTYPE html>
<html lang="pt-BR" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title>Suporte</title>
    <script th:src="@{${pluginBasePath} + '/_is/support-kit.js'}" defer></script>
</head>
<body>
    <form id="form">
        <img id="shot" alt="Print da tela" hidden>
        <label><input id="include-shot" type="checkbox" checked> Incluir o print</label>
        <input id="title" required>
        <textarea id="description" required></textarea>
        <p>O log do app no servidor será anexado para a equipe de suporte.</p>
        <button>Enviar</button>
    </form>
    <script>
        document.addEventListener('DOMContentLoaded', function () {   // roda depois do kit (defer)
            var $ = function (id) { return document.getElementById(id); };
            var capture = ISSupport.capture();          // print, console e contexto guardados pelo open()
            if (capture && capture.screenshot) { $('shot').src = capture.screenshot; $('shot').hidden = false; }
            $('form').addEventListener('submit', function (e) {
                e.preventDefault();
                ISSupport.submit({ title: $('title').value, description: $('description').value,
                                   includeScreenshot: $('include-shot').checked })
                    .then(function (ticket) { location.href = ISSupport.ticketUrl(ticket.externalId); });
            });
        });
    </script>
</body>
</html>
```

**Variáveis disponíveis nos templates** (injetadas por `AgentPanelController`):

| Variável | Valor |
|----------|-------|
| `pluginBasePath` | `/api/plugins/meu-agent` |
| `pluginAssetsPath` | `/api/plugins/meu-agent/assets` |

Para referenciar assets, use sempre `th:href` / `th:src` com `${pluginAssetsPath}` — nunca caminhos absolutos.

---

## Suporte: kit e `isp-support.html`

O usuário abre um chamado de suporte **de dentro do app**, com o print da tela em que estava, o
console do navegador, o contexto e o log do processo do app no servidor (infinitestack-back#1157).
O app não escreve Java para isso: inclui o kit do IS e a página `isp-support.html`.

**Prefixo reservado:** `{base_path}/_is/` pertence ao IS em todo app. O back atende essas rotas
antes do proxy e recusa (404) qualquer outra sob `_is/`, então **não mapeie rotas próprias nele**.

| Rota (servida pelo IS) | Para quê |
|---|---|
| `GET {base_path}/_is/support-kit.js` | O kit, o mesmo para todos os apps (inclui o `html-to-image`, sem CDN) |
| `GET {base_path}/_is/support-kit.css` | Estilo do botão flutuante (carregado pelo próprio kit) |
| `POST {base_path}/_is/support/tickets` | Abre o chamado em nome do usuário logado (cookie da sessão do app) |

**Inclua o kit no `<head>` de todo `isp-*.html`:**

```html
<script th:src="@{${pluginBasePath} + '/_is/support-kit.js'}" defer></script>
```

O kit:

1. Captura o console desde o carregamento (`console.*`, erros e promises rejeitadas), com tokens e
   senhas redigidos.
2. Mostra um botão flutuante **Suporte**. Para pôr o link no menu do app, desligue o botão com
   `data-is-support-button="off"` na tag `<script>` e chame `ISSupport.open()`.
3. No clique, tira o print da tela atual **antes** de navegar, guarda print, console e contexto
   (rota, viewport, idioma) e abre `{base_path}/support`.

| API | O que faz |
|---|---|
| `ISSupport.open()` | Captura e abre a página de suporte |
| `ISSupport.addContext({...})` | Acrescenta estado útil ao chamado (tela, registro aberto, filtros) |
| `ISSupport.capture()` | Na página de suporte: o que o `open()` guardou (`screenshot`, `consoleLines`, `context`) ou `null` |
| `ISSupport.submit({title, description, includeScreenshot})` | Envia o chamado; resolve com `{externalId, ...}`, rejeita com `error.status` |
| `ISSupport.ticketUrl(externalId)` | Link do chamado em **Meus chamados** no IS |

O IS completa o chamado sozinho: `origin=agent-app`, `pluginId`, nome e versão do app, se o
runtime está rodando e o fim do log do processo como anexo **interno** (visto só pela equipe de
suporte), com as senhas e tokens injetados pelo IS redigidos. O que o app manda em `context` não
sobrescreve esses campos. Elementos com o atributo `data-support-exclude` ficam fora do print.

**Contrato:** `isp-support.html` é obrigatório em app novo e recomendado nos existentes até a
próxima versão de cada um. Hoje o validador do `.ispz` só **avisa** quando falta; numa versão
futura do contrato vira erro.

---

## Scripts de build

### Pré-requisito

Java 17+ e Maven (`mvn`) no PATH — os apps deste repositório não commitam Maven wrapper. Os scripts devem estar em `scripts/`.

### `scripts/step1-build-jar.sh`

Compila o projeto e copia o JAR para `build/plugin.jar`.

```bash
#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PLUGIN_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
BUILD_DIR="$PLUGIN_ROOT/build"
mkdir -p "$BUILD_DIR"
cd "$PLUGIN_ROOT"
mvn -q -DskipTests clean package
JAR_PATH="$(ls "$PLUGIN_ROOT/target"/*.jar | grep -v 'original-' | head -n 1)"
cp "$JAR_PATH" "$BUILD_DIR/plugin.jar"
echo "[step1] Jar pronto em $BUILD_DIR/plugin.jar"
```

### `scripts/step2-stage-package.sh`

Monta o layout do pacote em `build/staging/` e gera `checksums.sha256`.

```bash
#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PLUGIN_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
PLUGIN_ID="meu-agent-plugin"          # ← ajuste para o plugin_id do manifest
BUILD_DIR="$PLUGIN_ROOT/build"
STAGING_DIR="$BUILD_DIR/staging/$PLUGIN_ID"
LAYOUT_ROOT="$PLUGIN_ROOT/package-layout/$PLUGIN_ID"

rm -rf "$BUILD_DIR/staging"
mkdir -p "$BUILD_DIR/staging"
cp -R "$LAYOUT_ROOT" "$STAGING_DIR"
cp "$BUILD_DIR/plugin.jar" "$STAGING_DIR/app/plugin.jar"

# checksums cobrindo todos os arquivos que o IS valida
(
  cd "$STAGING_DIR"
  sha256sum \
    app/plugin.jar \
    plugin-manifest.json \
    app/launch.properties \
    config/plugin-permissions.json \
    web/templates/isp-index.html \
    web/templates/isp-status.html \
    web/templates/isp-support.html \
    > checksums.sha256
)
echo "[step2] Staging pronto em $STAGING_DIR"
```

> Se o app tiver templates adicionais, inclua-os no `sha256sum`.

### `scripts/step3-create-ispz.sh`

Compacta o staging em `.zip` e renomeia para `.ispz`.

```bash
#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PLUGIN_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
PLUGIN_ID="meu-agent-plugin"          # ← ajuste
BUILD_DIR="$PLUGIN_ROOT/build"
STAGING_ROOT="$BUILD_DIR/staging"
OUTPUT_DIR="$PLUGIN_ROOT/out"
MANIFEST_PATH="$STAGING_ROOT/$PLUGIN_ID/plugin-manifest.json"

VERSION="$(grep '"version"' "$MANIFEST_PATH" | sed -E 's/.*"version"[[:space:]]*:[[:space:]]*"([^"]+)".*/\1/')"
mkdir -p "$OUTPUT_DIR"
ISPZ_PATH="$OUTPUT_DIR/$PLUGIN_ID-$VERSION.ispz"
rm -f "$ISPZ_PATH"

(cd "$STAGING_ROOT" && zip -r "$OUTPUT_DIR/$PLUGIN_ID-$VERSION.zip" "$PLUGIN_ID" >/dev/null)
mv "$OUTPUT_DIR/$PLUGIN_ID-$VERSION.zip" "$ISPZ_PATH"
echo "[step3] Pacote criado em $ISPZ_PATH"
```

### `scripts/build-all.sh`

Executa os três passos em sequência.

```bash
#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
"$SCRIPT_DIR/step1-build-jar.sh"
"$SCRIPT_DIR/step2-stage-package.sh"
"$SCRIPT_DIR/step3-create-ispz.sh"
echo "[build-all] Concluído."
```

Executar:

```bash
chmod +x scripts/*.sh
./scripts/build-all.sh
# gera: out/meu-agent-plugin-1.0.0.ispz
```

---

## Formato `.ispz`

Um arquivo `.ispz` é um ZIP renomeado. Internamente:

```
meu-agent-plugin-1.0.0.ispz
└── meu-agent-plugin/
    ├── plugin-manifest.json
    ├── checksums.sha256
    ├── app/
    │   ├── plugin.jar
    │   └── launch.properties
    ├── config/
    │   └── plugin-permissions.json
    ├── web/
    │   └── templates/
    │       ├── isp-index.html
    │       ├── isp-status.html
    │       └── isp-support.html
    └── docs/
        └── README.txt
```

O IS valida `checksums.sha256` na instalação — qualquer alteração manual nos arquivos empacotados causará rejeição.

---

## Agent App nativo (GraalVM)

Além do `app/plugin.jar` executado com `java -jar`, um app pode ser empacotado como **executável
nativo** compilado com GraalVM (`infinitestack-back#1369`). O `.ispz` traz `app/plugin` no lugar do
jar, e o manifest declara:

```json
{ "runtime": "native", "native": { "os": "linux", "arch": "x86_64", "glibc_min": "2.34" } }
```

Sem `runtime`, ou com `"jvm"`, o app é JVM, como sempre. O IS nunca compila: o binário é gerado
na máquina de quem desenvolve, dentro da imagem do GraalVM, para rodar na glibc 2.36 do contêiner do
IS. No `meu-clima-agent-app`, o nativo usou 118 MB de RSS contra a média de 250 MB dos apps JVM da
mesma instância, e subiu em 0,08 s contra 1,4 s.

- App novo: **[HOW_TO_CREATE_GRAALVM_AGENT_APPS.md](HOW_TO_CREATE_GRAALVM_AGENT_APPS.md)**, com as
  regras de código, o `pom.xml`, o script `scripts/build-native.sh`, o teste do binário e a instalação.
- App existente: **[HOW_TO_PORT_TO_GRAALVM_AGENT_APPS.md](HOW_TO_PORT_TO_GRAALVM_AGENT_APPS.md)**, com
  a avaliação das dependências, a instalação ao lado da versão JVM e o caminho de volta.

---

## Agent App em Python (FastAPI)

Um app também pode ser **Python**: um app ASGI (FastAPI, Starlette...) que o IS roda com uvicorn
(`infinitestack-back#1416`). O `.ispz` traz `app/main.py` e `app/requirements.txt`, sem jar nem
templates Thymeleaf, e o manifest declara:

```json
{ "runtime": "python", "python": { "entrypoint": "main:app" } }
```

O IS cria um ambiente virtual por versão na instalação (`pip install`), monta o app no `base_path`
e entrega a ele a identidade de quem chama num token assinado (`X-IS-Identity`), verificado pelo
SDK `infinitestack_app`. O resto é igual a um app JVM: proxy, RBAC, retenção, log e Process
Explorer. SSE e WebSocket passam pelo proxy. O exemplo `python-demo-app` ocupa ~51 MB de RSS.

- Guia: **[HOW_TO_CREATE_PYTHON_AGENT_APPS.md](HOW_TO_CREATE_PYTHON_AGENT_APPS.md)**.
- Exemplo testado: **[python-demo-app/](python-demo-app/)**.

---

## Instalação e gerenciamento via CLI do IS

O IS expõe comandos no terminal CLI (seção **Leverage → Chatbot** ou terminal admin).

### Instalar

```
plugininstall -path /caminho/absoluto/para/meu-agent-plugin-1.0.0.ispz
```

O IS irá:
1. Extrair e validar checksums
2. Copiar para o diretório de plugins
3. Alocar porta dinâmica
4. Iniciar o JAR com `java -jar plugin.jar --server.port=XXXX` + variáveis de ambiente
5. Aguardar `/api/runtime-health` responder `"ok"`
6. Registrar o app no frontend

### Listar instalados

```
lsplugin
```

Exibe `plugin_id`, versão, status do processo e porta.

### Desinstalar

```
uninstallplugin -id meu-agent-plugin@1.0.0
```

Para o processo e remove os arquivos.

---

## Roteamento no IS

Depois de instalado, todas as requisições para `/api/plugins/meu-agent/**` são proxeadas pelo `PluginRuntimeProxyController` do IS para `http://localhost:{porta_dinamica}/api/plugins/meu-agent/**`. O frontend acessa o app via esse proxy — sem CORS, sem configuração adicional.

```
GET /api/plugins/meu-agent/          → isp-index.html
GET /api/plugins/meu-agent/status    → isp-status.html
GET /api/plugins/meu-agent/api/runtime-health → "ok"
GET /api/plugins/meu-agent/assets/** → classpath:/static/**
```

---

## Portas internas do host

O backend do app fala com o IS por portas internas em `${IS_HOST_BASE_URL}/api/extensions/internal/**`,
autenticadas pelo par `X-IS-Plugin-Id` (`IS_PLUGIN_ID`) + `X-IS-Plugin-Internal-Token`
(`IS_PLUGIN_INTERNAL_TOKEN`). Elas só aceitam chamada de `127.0.0.1` sem cabeçalho de proxy:
**nunca** são chamadas pelo front do app, e o token nunca chega ao navegador.

| Porta | Para quê |
|---|---|
| `/api/extensions/internal/llm` | usar o LLM ativo do IS |
| `/api/extensions/internal/whatsapp` | rotas e fluxos pendentes do WhatsApp |
| `/api/extensions/internal/catalog` | catalogar as tabelas gold do app e ler o catálogo |
| `/api/extensions/internal/plugins/{outro-app}/**` | chamar outro Agent App instalado |
| `/api/extensions/internal/workflows` | iniciar, acompanhar e parar rodadas de workflows do IS, com parâmetros que chegam ao script Python (`infinitestack-back#1280`) |

### Workflows do IS

O app pode disparar um workflow, passar `params` que chegam ao `--context` do script Python daquela
rodada, ler o log enquanto roda, saber quando terminou (`done` + `result`) e parar a rodada.

O que o app pode controlar é liberado **por instância**, pelo operador, em
`/opt/infinitestack/etc/<plugin_id>-workflows.json`. Sem o arquivo, nada é permitido.

Guia completo, com cliente Java, espera pelo fim da rodada, erros e teste com curl:
**[AGENT_APPS_WORKFLOWS_COMMUNICATION.md](AGENT_APPS_WORKFLOWS_COMMUNICATION.md)**.

---

## Configuração do app

Os parâmetros próprios do app e dos pacotes do Skills Lab ligados a ele ficam num documento JSON
validado por JSON Schema, e não em `application.properties` ou `.env`. O pacote traz o schema e os
padrões em `config/`, e a instância sobrescreve o que muda nela em
`/opt/infinitestack/etc/data/<plugin_id>.config.json`. Os dados são apontados por referência
(tabela, mirror, fonte do catálogo, URI de storage) e a credencial só pelo nome, nunca pelo valor.
Quem edita a instância é um `ADMIN` ou `SCICROP`, pela tela de Configurações do próprio app (ver
**App bar e shell**). A gravação usa revisão, e quem salva sobre uma versão que outra
pessoa já mudou recebe `409` em vez de sobrescrever.

O `application.properties` continua com o contrato com o host (`infinitestack.plugin.*`,
datasource, `infinitestack.host.*`, LLM ativo).

Especificação completa, com o schema do envelope, os tipos de referência, a mescla e a migração:
**[AGENT_APPS_CONFIG.md](AGENT_APPS_CONFIG.md)**.

---

## Exemplo de novo endpoint

```java
@RestController
@RequestMapping("${infinitestack.plugin.base-path}/api/relatorio")
public class RelatorioController {

    private final JdbcTemplate jdbc;

    public RelatorioController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return jdbc.queryForList("SELECT * FROM minha_tabela LIMIT 100");
    }
}
```

O `JdbcTemplate` é autoconfigurado a partir do `DataSource` criado em `PluginDataSourceConfig` com as credenciais injetadas pelo IS.

---

## `.gitignore` recomendado

```
target/
build/staging/
build/plugin.jar
out/
*.ispz
```

Commite o `package-layout/` completo (exceto `plugin.jar` e `checksums.sha256`, que são gerados automaticamente) e o `plugin-manifest.json` raiz.

---

## App bar e shell

Todo Agent App usa a mesma moldura: **app bar** no topo, **rail** com as telas à esquerda e
**barra da página** acima do conteúdo. O kit pronto está em [`app-shell/`](app-shell/) e o desenho,
as regras de cada item e os componentes, em [design.md](design.md) §4 e §5.

### Como incluir

1. Copie a pasta [`app-shell/`](app-shell/) (só `isp-shell.css`, `isp-shell.js`, `isp-i18n.js`, `isp-table.js`, `is-logo.svg` e `fonts/`) para
   `src/main/resources/static/isp-shell/`. As fontes são referenciadas pelo CSS com caminho
   relativo; nada sai do pacote.
2. No `<head>` de `isp-index.html`, o kit de suporte do IS com o botão flutuante desligado e o
   shell antes do CSS do app:

```html
<script th:src="@{${pluginBasePath} + '/_is/support-kit.js'}" data-is-support-button="off" defer></script>
<link rel="stylesheet" th:href="@{${pluginAssetsPath} + '/isp-shell/isp-shell.css'}">
<style>
    :root { --app: #2dd4bf; --app-ink: #04201c; --app-soft: rgb(45 212 191 / 0.14); }  /* the app color */
</style>
<script th:src="@{${pluginAssetsPath} + '/isp-shell/isp-shell.js'}" defer></script>
```

3. `<body class="isp-body">` com o app bar e, embaixo, `.isp-frame` (rail + telas). Copie a
   marcação de [`app-shell/exemplo.html`](app-shell/exemplo.html), que abre direto no navegador.
4. O controller passa ao template o que o app bar mostra:

| Atributo do modelo | De onde vem | Para quê |
|---|---|---|
| `isAdmin` | `X-IS-Role` é `ADMIN` ou `SCICROP` (ver abaixo) | desenhar o botão de Configurações |
| `appVersion` | versão do `pom.xml` filtrada no `application.properties` (`app.version=@project.version@`) | `Agent App · v<versão>` |

### Ícone do app (`icon.png` na raiz do repo)

Todo app tem **um** ícone, num arquivo só: `icon.png` na **raiz do repositório**, ao lado do
`pom.xml`. É a fonte de verdade da identidade visual do app e serve a dois lugares:

| Onde | Como chega lá |
|---|---|
| Card do app na loja e no Agent Fleet | enviado no admin da loja do hub (imagem do produto). Não vai no manifesto nem no `.ispz` |
| App bar (`.isp-logo`, item 2) | o build copia para o classpath (`static/app/icon.png`) e o kit o desenha como máscara na cor do app |

Formato:

- **PNG 512x512**, quadrado, com **fundo transparente**.
- Desenho em **uma cor só** (preto), centrado, com uns 10% de margem; sem texto, sem moldura e sem
  fundo colorido. A cor vem de quem desenha: no app bar o desenho toma o `--app-ink` sobre o
  `--app`, então funciona nos dois temas e com qualquer cor de app.
- Fundo branco opaco não serve no app bar: a máscara usa a transparência do PNG, e um fundo opaco
  vira um quadrado cheio.

**No build**, uma execução do `maven-resources-plugin` copia o arquivo para o classpath. Não declare
`<resources>` no `<build>`: isso substitui a configuração do `spring-boot-starter-parent` e desliga o
filtro do `application.properties` (`app.version=@project.version@`).

```xml
<plugin>
    <artifactId>maven-resources-plugin</artifactId>
    <executions>
        <execution>
            <id>app-icon</id>
            <phase>process-resources</phase>
            <goals><goal>copy-resources</goal></goals>
            <configuration>
                <outputDirectory>${project.build.outputDirectory}/static/app</outputDirectory>
                <resources>
                    <resource>
                        <directory>${project.basedir}</directory>
                        <includes><include>icon.png</include></includes>
                    </resource>
                </resources>
            </configuration>
        </execution>
    </executions>
</plugin>
```

**No app bar**, no lugar do SVG do exemplo:

```html
<span class="isp-logo" aria-hidden="true">
    <span class="isp-logo-icon" th:style="'--app-icon: url(' + ${pluginAssetsPath} + '/app/icon.png)'"></span>
</span>
```

O app continua podendo usar um SVG inline no `.isp-logo` (como em `app-shell/exemplo.html`), mas
o `icon.png` na raiz existe do mesmo jeito: é ele que vai para a loja.

### Itens do app bar

Ordem fixa; os opcionais somem sem deixar buraco (tabela completa em [design.md](design.md) §4.1):

| # | Item | Obrigatório | Marcação |
|---|---|---|---|
| 1 | Voltar ao IS | sim | `<a class="isp-back" href="#" data-isp-back>` com seta, `<img th:src="@{${pluginAssetsPath} + '/isp-shell/is-logo.svg'}" alt="">` e "InfiniteStack" — o JS aponta para `<origem>/agents/fleet` |
| 2 | Ícone, nome e versão | sim | `.isp-brand` com `.isp-logo` (o `icon.png` da raiz, ver acima), `h1.isp-app-name`, `.isp-app-ver` |
| 3 | Contexto de dados | não | `.isp-context` |
| 4 | Busca do app | não | `button.isp-search[data-isp-search]` (`Ctrl K`) |
| 5 | Status | não | `.isp-status[data-isp-status]` + `ISPShell.setStatus(tom, texto, detalhe)` |
| 6 | Vídeos de ajuda | não | `.isp-ib` |
| 7 | Suporte | sim | `.isp-ib[data-isp-support][data-support-exclude]` (ou `data-isp-pop` para um menu) |
| 8 | Avisos | não | `.isp-ib[data-isp-pop]` + `.isp-badge-dot` |
| 9 | Configurações | se o app tem | `.isp-ib` com `th:if="${isAdmin}"` |
| 10 | Idioma | sim (pt, en, es) | `.isp-ib[data-isp-pop]` + menu de `menuitemradio` com `data-i18n-locale` (ver **Idiomas**) |
| 11 | Tema | se o app tem modo claro | `.isp-ib.isp-theme[data-isp-theme="<plugin_id>-tema"]` |

- **Ícone com dica.** Todo botão só de ícone é SVG inline com `title` (a dica) e `aria-label` com o
  mesmo texto. O tema troca a dica conforme o modo.
- **Nada do app no app bar.** A ação de uma tela vai na barra da página (`.isp-pagebar`) ou no corpo.
- **Voltar ao IS** navega na mesma aba para o *Agent Fleet* da instância (mesma origem do app,
  que é servido em `/api/plugins/<id>/`).

### Idiomas (pt-BR, inglês e espanhol)

Todo app tem a interface em **português (Brasil), inglês e espanhol**, com o motor do kit,
[`app-shell/isp-i18n.js`](app-shell/isp-i18n.js). Os textos do app ficam num arquivo próprio,
`src/main/resources/static/app/messages.js`, com as três línguas e as mesmas chaves:

```js
I18N.register({
    pt: { 'campaigns.title': 'Campanhas', 'campaigns.sent': '{count} enviadas' },
    en: { 'campaigns.title': 'Campaigns', 'campaigns.sent': '{count} sent' },
    es: { 'campaigns.title': 'Campañas',  'campaigns.sent': '{count} enviadas' }
});
```

No `<head>`, sem `defer` (o script da página usa o `I18N` logo que roda):

```html
<script th:src="@{${pluginAssetsPath} + '/isp-shell/isp-i18n.js'}"></script>
<script th:src="@{${pluginAssetsPath} + '/app/messages.js'}"></script>
```

- **Texto fixo** do HTML leva a chave: `data-i18n` (texto), `data-i18n-placeholder`,
  `data-i18n-title` (dica e `aria-label` de botão de ícone), `data-i18n-aria`. O texto em português
  continua no HTML como reserva.
- **Texto montado no JS** sai de `I18N.t('chave', { nome: valor })`; nunca uma frase fixa no JS.
- **Datas, números e ordenação** usam `I18N.tag` (`pt-BR`, `en-US`, `es-ES`) no `Intl` e em
  `toLocaleString`, não um `'pt-BR'` fixo.
- O script da página chama `I18N.apply()` uma vez e escuta `app-locale` para redesenhar o que o
  JS desenhou (listas, tabelas, mensagens).
- **Qual idioma:** a escolha feita em qualquer app (`localStorage['isp.locale']`, comum a todos), senão
  o idioma do IS (`localStorage['is.locale']`, mesma origem), senão inglês, como o IS. Escolher
  pt ou en no app grava também o `is.locale`; espanhol não existe no front do IS e não é gravado lá.
- **Menu de idioma** (item 10 do app bar):

```html
<button type="button" class="isp-ib" data-isp-pop="pop-lang" data-i18n-title="shell.language" title="Idioma" aria-label="Idioma">...</button>
<div class="isp-pop" id="pop-lang" role="menu" hidden>
    <button type="button" class="isp-menu-item" role="menuitemradio" data-i18n-locale="pt"></button>
    <button type="button" class="isp-menu-item" role="menuitemradio" data-i18n-locale="en"></button>
    <button type="button" class="isp-menu-item" role="menuitemradio" data-i18n-locale="es"></button>
</div>
```

  O kit põe o nome de cada idioma nele mesmo (Português (Brasil), English, Español) e marca o atual.
- O botão de tema troca a dica conforme o idioma: atualize `data-label-light` e `data-label-dark`
  no `app-locale`.
- O que vem do servidor e aparece na tela (mensagens de erro da API) continua no idioma do
  servidor; prefira devolver um código e traduzir no navegador.

### API do `isp-shell.js`

| Atributo / função | O que faz |
|---|---|
| `data-isp-back` | aponta o link para o *Agent Fleet* do IS |
| `data-isp-pop="<id>"` | abre e fecha o popover `#<id>`; fecha com clique fora e `Esc` |
| `data-isp-support` | chama `ISSupport.open()` (o kit pode faltar numa versão antiga do IS: nada acontece) |
| `data-isp-search` | `Ctrl K` / `⌘K` clica no botão |
| `data-isp-theme="<chave>"` | alterna o tema, grava em `localStorage[<chave>]` e emite `app-theme` |
| `data-isp-nav="<tela>"` | item do rail: marca `aria-current` e emite `isp-screen` com `{ screen }` (link com `href` de verdade navega normalmente) |
| `ISPShell.setScreen(tela)` | marca a tela atual no rail (quando a troca vem do app) |
| `ISPShell.setStatus(tom, texto, detalhe)` | preenche o status (`ok`, `warn`, `err`, `busy` ou vazio) |
| `ISPShell.setCount(tela, n)` / `ISPShell.setBadge(id, on)` | contador no item do rail / bolinha num botão |

### Configurações: só admin, decidido no servidor

- O proxy do IS põe `X-IS-Role` em cada requisição. Admin é **`ADMIN` ou `SCICROP`**.
- **O botão nem é desenhado para outros papéis.** O controller passa `isAdmin` ao template e o
  `th:if="${isAdmin}"` tira o botão do HTML. Esconder com CSS ou JS não serve: o HTML chegaria ao
  navegador do mesmo jeito.
- **Toda rota de configuração confere o papel de novo** e responde `403` para quem não é admin.
  Esconder o botão é conveniência, a proteção está na rota.
- **Fora do IS** (dev local, sem `IS_PLUGIN_INTERNAL_TOKEN`), a requisição sem headers conta como
  ADMIN local, para a tela poder ser desenvolvida. Dentro do IS, requisição sem `X-IS-User-Id` é
  recusada. `X-IS-Role: ANONYMOUS`, das rotas públicas, nunca é admin.

```java
// In AgentPanelController: true only for ADMIN or SCICROP, as stated by the IS proxy.
@GetMapping
public String index(Model model, HttpServletRequest request) {
    populateModel(model);
    model.addAttribute("isAdmin", isAdmin(request));
    return "isp-index";
}

private boolean isAdmin(HttpServletRequest request) {
    String role = request.getHeader("X-IS-Role");
    if (role == null || role.isBlank()) {
        return !runningInHost;   // local dev without the host counts as ADMIN
    }
    return "ADMIN".equals(role) || "SCICROP".equals(role);
}
```

`runningInHost` é `true` quando `IS_PLUGIN_INTERNAL_TOKEN` está definido. O
`CurrentUserResolver` do `is-plan-seq-agent-app` já faz isso e pode ser copiado.

A tela é do próprio app, num modal ou painel do `isp-index.html`, e lê e grava pelo contrato de
**[AGENT_APPS_CONFIG.md](AGENT_APPS_CONFIG.md)** (seção 9): `GET`/`PUT {base_path}/api/app-config`,
com revisão e `409` quando outra pessoa salvou antes.

### Suporte

O kit, as rotas `_is/` e a página `isp-support.html` estão em
[Suporte: kit e `isp-support.html`](#suporte-kit-e-isp-supporthtml). Com o shell, o app inclui o
kit no `<head>` com o botão flutuante desligado, porque o botão fica no app bar:

```html
<script th:src="@{${pluginBasePath} + '/_is/support-kit.js'}" data-is-support-button="off" defer></script>
```

O botão com `data-isp-support` chama `ISSupport.open()` (o `isp-shell.js` faz isso). O
`data-support-exclude` no botão tira ele do print do chamado. App que ainda não tem o shell mantém
o botão flutuante do kit.

---

## Modo claro e escuro

O tema **escuro é o padrão** (ver [design.md](design.md) §1). O app pode oferecer um **modo claro**
como opção de quem usa, pelo botão de tema do app bar. A escolha fica no navegador de cada pessoa
(`localStorage`); nada vai para o servidor.

### 1. Cores só em variáveis

Toda cor de superfície, texto, borda e tom de fundo é uma variável CSS. Os valores escuros ficam em
`:root`; os claros, em `:root[data-theme="light"]`. Nenhuma regra do CSS repete um hexadecimal de
superfície ou texto: se repetir, aquele ponto não muda de modo.

```css
:root {
    color-scheme: dark;
    --is-bg: #0d141d;
    --is-s1: #151c25;
    --is-s2: #192029;
    --is-text: #dce3f0;
    --is-muted: #98a1b0;
    /* ... */
}

:root[data-theme="light"] {
    color-scheme: light;
    --is-bg: #f7f9fc;
    --is-s1: #ffffff;
    --is-s2: #f1f4f9;
    --is-text: #111827;
    --is-muted: #5b6472;
    /* ... */
}
```

Os valores dos dois modos já estão no `isp-shell.css` (os mesmos do front do IS); o CSS do app só
usa as variáveis. Lista completa em [design.md](design.md) §2.

- **Troque só o que é fundo.** Superfícies, texto, bordas, linhas de grade e os tons de fundo de
  mensagens (erro, aviso, sucesso, informação) mudam. Cores que **significam** algo (escala de
  valores, status, categorias, séries de gráfico) ficam iguais nos dois modos: o que muda é o
  fundo em que elas assentam.
- `color-scheme` faz o navegador desenhar barras de rolagem, `<select>` e campos de data no modo
  certo.

### 2. Sem piscar na abertura

A escolha salva é aplicada no `<head>`, antes do primeiro desenho. Sem isso a página abre escura e
pisca para clara. Use uma chave própria do app (`<plugin_id>-tema`):

```html
<head>
    ...
    <script>
        try {
            if (localStorage.getItem('meu-agent-tema') === 'light') {
                document.documentElement.setAttribute('data-theme', 'light');
            }
        } catch (e) { /* no storage (private window, blocked): stays dark */ }
    </script>
</head>
```

O script não tem `[[` nem `]]`, que o Thymeleaf interpretaria.

### 3. O botão

O botão de tema do app bar (item 11, o último das ações), com a lua no modo escuro (vai para o
claro) e o sol no modo claro (volta ao escuro). O `isp-shell.js` alterna o atributo, grava a
escolha e emite o evento `app-theme` (`detail: { light }`); a chave é a mesma do script do `<head>`.

```html
<button type="button" class="isp-ib isp-theme" data-isp-theme="meu-agent-tema" title="Modo claro" aria-label="Modo claro">
    <svg class="isp-i isp-moon" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>
    <svg class="isp-i isp-sun" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="4"/>
        <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>
</button>
```

As dicas são "Modo claro" e "Modo escuro"; para outro idioma, passe `data-label-light` e
`data-label-dark` no botão.

### 4. O que não muda sozinho

- **Gráficos em `<canvas>`** (Chart.js e afins) recebem cores em JavaScript, não do CSS. Leia a
  variável na hora de desenhar (`getComputedStyle(document.documentElement).getPropertyValue('--muted')`)
  e redesenhe ao receber o evento `app-theme`.
- **SVG desenhado por JS:** o atributo `fill="..."` não aceita `var(--x)`. Para uma cor que depende
  do modo, use `style="fill: var(--x)"`.
- **Cor escrita em `element.style`** pelo JS: use `'var(--text)'`, não um hexadecimal.
- **Mapas com imagem de satélite ou tiles** não mudam: a cena é a mesma nos dois modos. Mudam as
  caixas flutuantes, legendas e contornos desenhados por cima.

Teste as telas nos dois modos antes de empacotar, inclusive gráficos, mapas, modais e editores.

---

## Checklist antes de empacotar

- [ ] `plugin_id` em `plugin-manifest.json` é único e sem espaços
- [ ] **O DDL cria `apps` com `CREATE SCHEMA IF NOT EXISTS` e qualifica todas as instruções**
- [ ] **Toda tabela e índice criados pelo app começam com o `plugin_id` em snake_case**
- [ ] `base_path` segue o padrão `/api/plugins/{slug}`
- [ ] `PluginRuntimeController` expõe `GET {base_path}/api/runtime-health` → `"ok"`
- [ ] `AgentPanelController` expõe `GET {base_path}/` retornando `"isp-index"`
- [ ] Todos os templates começam com `isp-`
- [ ] `AgentPanelController` expõe `GET {base_path}/support` retornando `"isp-support"`
- [ ] Todo `isp-*.html` inclui `{base_path}/_is/support-kit.js` no `<head>`
- [ ] Nenhuma rota própria sob `{base_path}/_is/` (reservado ao IS)
- [ ] `checksums.sha256` lista todos os templates e arquivos críticos
- [ ] `allows_own_user_store: false` e `allows_own_datasource: false` no manifest
- [ ] `requires_host_authentication: true` e `requires_host_authorization: true`
- [ ] Assets JS/CSS em `classpath:/static/` (sem CDN externo se `local_assets_only: true`)
- [ ] UI segue a identidade visual do IS — ver checklist de design em **[design.md](design.md)**
- [ ] Se o app oferece modo claro: cores só em variáveis, escolha aplicada no `<head>`, botão de tema no app bar e telas testadas nos dois modos (ver **Modo claro e escuro**)
- [ ] `icon.png` na raiz do repo (PNG 512x512, fundo transparente, desenho em uma cor) e copiado para `static/app/` no build (ver **Ícone do app**)
- [ ] Interface em pt-BR, inglês e espanhol com o `isp-i18n.js` do kit e `static/app/messages.js` (ver **Idiomas**)
- [ ] Shell do [`app-shell/`](app-shell/) em `static/isp-shell/`: app bar com Voltar ao IS, ícone + nome + versão e Suporte; Configurações só para admin; opcionais na ordem de design.md §4.1; ícones com dica (`title` + `aria-label`) (ver **App bar e shell**)
- [ ] Botão de Configurações só desenhado para `ADMIN`/`SCICROP` (`th:if`), e as rotas de configuração respondem `403` para os outros papéis
- [ ] Chamadas a `/api/extensions/internal/**` só no backend, com `IS_HOST_BASE_URL` e o token lido do ambiente
- [ ] Se o app controla workflows: o `<plugin_id>-workflows.json` que ele precisa está documentado no README do app
- [ ] Se o app tem configuração própria: `config/app-config.schema.json` e `config/app-config.json` no pacote e no `checksums.sha256`, sem nenhum valor de credencial (ver **[AGENT_APPS_CONFIG.md](AGENT_APPS_CONFIG.md)**)
- [ ] Build limpo: `./scripts/build-all.sh` sem erros

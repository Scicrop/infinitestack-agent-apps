# CLAUDE.md

@AGENTS.md

Arquitetura: [ARCHITECTURE.md](ARCHITECTURE.md). Contrato técnico de um Agent App: [README.md](README.md).

- Antes de criar tabela, controller ou template, leia a seção correspondente do
  [README.md](README.md). Antes de mexer em UI, leia o [design.md](design.md). Configuração própria
  do app: [AGENT_APPS_CONFIG.md](AGENT_APPS_CONFIG.md); workflows:
  [AGENT_APPS_WORKFLOWS_COMMUNICATION.md](AGENT_APPS_WORKFLOWS_COMMUNICATION.md); nativo:
  `HOW_TO_*_GRAALVM_AGENT_APPS.md`; Python: `HOW_TO_CREATE_PYTHON_AGENT_APPS.md`.
- Para validar uma mudança de UI no app rodando, suba o app localmente com
  `mvn spring-boot:run` dentro do diretório do app. Ele usa os defaults `${VAR:default}` do
  `application.properties`, que exigem um Postgres local. Abra `http://localhost:8080{base_path}/`.
- Modo claro: o tema escuro é o padrão, e o modo claro é uma opção de quem usa, por um botão no
  header. Para criar ou mexer nele, siga a seção "Modo claro e escuro" do [README.md](README.md)
  e valide as telas nos dois modos.

**Manutenção:** mudança importante que afete AGENTS.md ou ARCHITECTURE.md (build/teste/empacotamento,
integração com o host ou outro repo, contrato de API, env vars, fluxo de dados, convenção) atualiza
esses arquivos no mesmo PR. App novo não entra aqui: é repo próprio em `../apps/<nome>/`, seguindo o
contrato do README.

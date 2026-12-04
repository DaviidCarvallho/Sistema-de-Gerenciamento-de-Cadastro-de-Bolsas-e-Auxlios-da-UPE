# SGBA — Sistema de Gerenciamento de Bolsas e Auxílios da UPE

O **SGBA (Sistema de Gerenciamento de Bolsas e Auxílios da Universidade de Pernambuco)** é um projeto desenvolvido com o objetivo de centralizar e organizar o processo de gerenciamento de inscrições em programas de bolsas e auxílios oferecidos pela UPE.

A proposta é disponibilizar um ambiente digital no qual estudantes possam consultar editais, realizar inscrições e acompanhar o andamento de suas solicitações. Além disso, o sistema contará com funcionalidades administrativas para o gerenciamento de programas, editais, documentos e análise das submissões.

O projeto está sendo desenvolvido utilizando **Java e Spring Boot**, seguindo uma arquitetura em camadas e utilizando o padrão de persistência de dados com JPA.

---

## 🎯 Objetivos do projeto

- Centralizar o gerenciamento de programas de bolsas e auxílios da UPE.
- Facilitar o acesso dos estudantes aos editais disponíveis.
- Organizar o processo de inscrição e envio de documentos.
- Permitir o acompanhamento do status das submissões.
- Oferecer ferramentas administrativas para gerenciamento e análise das inscrições.
- Manter um histórico das alterações realizadas nas solicitações.

## 👥 Perfis de usuários

O sistema prevê diferentes perfis de acesso, com permissões específicas:

| Perfil | Responsabilidades |
|---|---|
| **Aluno** | Consultar editais, realizar inscrições, anexar documentos e acompanhar suas submissões. |
| **Professor** | Atuar como orientador nas submissões que exigem orientação acadêmica. |
| **Gerenciador** | Administrar programas, editais, inscrições, documentos e alterações de status. |

## ⚙️ Funcionalidades previstas

### Para estudantes
- Cadastro e autenticação no sistema.
- Consulta de programas de bolsas e auxílios.
- Visualização de editais e seus requisitos.
- Realização e envio de inscrições.
- Preenchimento de informações e respostas solicitadas pelos editais.
- Anexação de documentos comprobatórios.
- Consulta do protocolo e acompanhamento do status da inscrição.
- Recebimento de notificações sobre atualizações.

### Para gerenciadores
- Cadastro e gerenciamento de programas de bolsas e auxílios.
- Publicação e gerenciamento de editais.
- Definição de documentos e informações exigidos em cada edital.
- Consulta e análise das inscrições recebidas.
- Validação de documentos anexados.
- Atualização do status das submissões.
- Consulta ao histórico de alterações.
- Exportação de informações das inscrições.

## 🏗️ Arquitetura do projeto

O projeto segue uma **arquitetura em camadas**, buscando separar as responsabilidades e facilitar a manutenção, organização e evolução do código.

A estrutura está organizada da seguinte maneira:

```text
src/
└── main/
    └── java/
        └── br/
            └── edu/
                └── upe/
                    └── sgba/
                        ├── config/
                        ├── controller/
                        ├── dto/
                        ├── entity/
                        ├── exception/
                        ├── repository/
                        ├── service/
                        └── SgbaApplication.java
```

### Responsabilidades das camadas

| Camada | Responsabilidade |
|---|---|
| `config` | Centralizar configurações gerais da aplicação. |
| `controller` | Receber e tratar as requisições HTTP. |
| `dto` | Definir objetos utilizados na transferência de dados. |
| `entity` | Representar as entidades e o mapeamento das tabelas do banco de dados. |
| `exception` | Organizar o tratamento de exceções da aplicação. |
| `repository` | Responsável pelo acesso e persistência dos dados. |
| `service` | Concentrar as regras de negócio e operações da aplicação. |

## 🗃️ Modelagem de dados

A modelagem do banco de dados foi estruturada para representar os principais elementos envolvidos no gerenciamento de bolsas e auxílios.

As entidades inicialmente definidas são:

| Entidade | Descrição |
|---|---|
| `Usuario` | Armazena os dados de identificação e acesso dos usuários. |
| `Aluno` | Representa as informações acadêmicas e pessoais dos estudantes. |
| `ProgramaBolsa` | Representa os programas de bolsas e auxílios oferecidos. |
| `Edital` | Armazena os dados dos editais vinculados aos programas. |
| `ExigenciaEdital` | Define os documentos exigidos em cada edital. |
| `PerguntaEdital` | Armazena as perguntas adicionais de um edital. |
| `Submissao` | Representa uma inscrição realizada por um estudante. |
| `RespostaSubmissao` | Armazena as respostas fornecidas pelo estudante. |
| `DocumentoAnexo` | Representa os documentos enviados durante uma inscrição. |
| `HistoricoStatus` | Registra as alterações de status das submissões. |
| `Notificacao` | Armazena as notificações destinadas aos usuários. |

As entidades utilizam relacionamentos JPA para representar as associações definidas na modelagem, incluindo relacionamentos `OneToOne`, `OneToMany` e `ManyToOne`.

## 🛠️ Tecnologias utilizadas

- **Java 21** — Linguagem de programação.
- **Spring Boot** — Framework para desenvolvimento da aplicação.
- **Spring Data JPA** — Abstração para persistência e acesso aos dados.
- **Hibernate** — Implementação de ORM utilizada pelo JPA.
- **PostgreSQL** — Sistema gerenciador de banco de dados.
- **Maven** — Gerenciamento de dependências e construção do projeto.
- **Lombok** — Redução de código repetitivo nas classes Java.
- **Jakarta Validation** — Suporte à validação de dados.

## 📈 Estado atual do desenvolvimento

O projeto está **funcional de ponta a ponta** (login → candidatura → avaliação), com os
checkpoints 1–4 concluídos e o checkpoint 5 (integração front↔back) em revisão final:

| Checkpoint | Entrega |
|---|---|
| **cp1** | Protótipo navegável do front (Vite + React + TS, 12 telas) — `Mur1love/SGBA-Frontend` |
| **cp2** | DER v3 (`docs/der.dbml`) + auditoria das entidades |
| **cp3** | Entidades ↔ DER, 11 repositories, services com RN01–RN12, controllers REST, coleções Insomnia/Postman (`docs/insomnia`, `docs/postman`) |
| **cp4** | Bean Validation (`@Valid`), tratamento de erros centralizado (D2), **autenticação por sessão** + RBAC (`@PreAuthorize`), seed com credenciais reais + suíte de testes de segurança (401/403/400) |
| **cp5** | Front integrado à API real (camada `src/api/**`), fluxos ponta a ponta, docs de arguição (este repo) |

**Documentação de arquitetura:** [`docs/arquitetura.md`](docs/arquitetura.md) — camadas, fluxo de
um request, mapa RN → arquivo:método, matriz de rotas × papéis e o que não está pronto.

**Credenciais de desenvolvimento** (seed do profile `dev`, Issues #14/#17 — **não** são
credenciais de produção; o seed só roda com `@Profile("dev")`):

| Papel | E-mail | Senha |
|---|---|---|
| Aluno | `aluno@upe.br` | `aluno@123` |
| Professor | `professor@upe.br` | `professor@123` |
| Gerenciador | `gerenciador@upe.br` | `gerenciador@123` |

**Como rodar back + front juntos:**

```bash
# 1 · banco do dev
docker compose up -d
# 2 · back-end (profile dev aplica o seed na primeira execução)
export JAVA_HOME=$HOME/.jdks/jdk-21.0.13+9   # se o javac não estiver no PATH
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
# 3 · front-end (proxy /api -> :8080 já configurado), em outro terminal
cd ../sgba-frontend/frontend && npm run dev   # http://localhost:5173
```

> Se o login falhar com `401 CREDENCIAIS_INVALIDAS` usando a senha correta, o volume do banco tem
> o seed antigo (senha placeholder do cp3): `docker compose down -v && docker compose up -d` e
> suba o back de novo — o log do seed avisa sobre isso.

## ▶️ Como executar o projeto

### Pré-requisitos

Antes de executar a aplicação, é necessário ter instalado:

- **JDK 21** (o projeto compila com `--release 21`; um JRE não serve — precisa do `javac`).
- Docker + Docker Compose (para o banco do profile `dev`).
- Uma IDE de sua preferência, como IntelliJ IDEA, Eclipse ou VS Code.

> **Dica:** se o `javac` não estiver no PATH, aponte o `JAVA_HOME` para um JDK 21 (por exemplo `~/.jdks/jdk-21.x`) antes de usar o wrapper: `export JAVA_HOME=$HOME/.jdks/jdk-21.0.13+9`.
> Se `./mvnw` falhar com "permissão negada": `chmod +x mvnw`.

### Clonando o repositório

```bash
git clone URL_DO_REPOSITORIO
```

Acesse a pasta do projeto:

```bash
cd SGBA
```

### Configuração do banco de dados

Crie um banco de dados PostgreSQL para o projeto e configure as credenciais de acesso no arquivo `application.properties` ou `application.yml`, conforme a configuração utilizada na aplicação.

Exemplo:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/sgba
spring.datasource.username=SEU_USUARIO
spring.datasource.password=SUA_SENHA

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

**Importante:** não compartilhe senhas ou credenciais reais no repositório. Utilize variáveis de ambiente ou configurações locais para informações sensíveis.

### Executando a aplicação

Com o banco de dados configurado, execute:

```bash
./mvnw spring-boot:run
```

No Windows:

```bash
mvnw.cmd spring-boot:run
```

---

## 🚀 Execução rápida (Checkpoint 3 — Issue 1: Fundação)

### 1. Subir o PostgreSQL (profile `dev`)

O `compose.yaml` sobe o PostgreSQL **16** (db `sgba`, usuário `sgba`, senha `sgba`, porta `5432`,
com healthcheck e volume persistente):

```bash
docker compose up -d
```

Confirme que ficou saudável: `docker compose ps` (STATUS `healthy`).

### 2. Rodar a aplicação com o profile `dev`

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

No Windows:

```bash
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

O app cria o schema (`ddl-auto=update`) e, na primeira carga, o **seed de desenvolvimento**:
procure no log por `[DevSeedData] Seed aplicado` (com o contrato de IDs/e-mails/editais impresso).

### 3. Recarregar o seed

O seed é **idempotente** (se já existirem usuários, só registra no log). Para recarregar do zero:

```bash
docker compose down -v      # remove o volume com os dados
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### 4. Smoke test da base de erros (D2)

Qualquer rota não mapeada responde **404** com `ErrorResponse`:

```bash
curl -i http://localhost:8080/api/inexistente
# {"status":404,"erro":"RECURSO_NAO_ENCONTRADO","mensagem":"Rota não mapeada na aplicação"}
```

### 5. Rodar os testes automatizados (profile `test`, H2 in-memory — não precisa do PG)

```bash
./mvnw test
```

### 6. Suíte de testes no Insomnia (workspace completo do Checkpoint 3)

Importe `docs/insomnia/sgba-checkpoint3.insomnia.json` (Insomnia → **Import** → **File**
ou arraste o arquivo para a janela). O workspace cobre **todas as Issues 1–6** com 8 pastas
e 85 requests; a coleção Postman equivalente está em `docs/postman/sgba-checkpoint3.postman_collection.json`:

- **0 · Fundação** (rota inexistente → 404 D2) · **1 · Usuários** (RN01/duplicados/201+Location) ·
  **2 · Alunos** (Issue #26: `POST` cria usuário + perfil em uma chamada; MapsId, duplicatas) · **3 · Programas**
  (janela por datas, filtros paginados, `encerrar` 200→409) · **4 · Editais**
  (formulário dinâmico: perguntas/exigências com uniques, upload/download do PDF);
- **5 · Submissões — ciclo de vida** (módulo central): rascunho (RN08/RN10) → respostas+termo (RN03/upsert)
  → **enviar** (RN05 janela, RN12 completude, RN02 protocolo `#AAAA-XXXX`, RN09 snapshot) → transições
  RF16 pelo gerenciador (RN04 motivo, §9.2 `PERMISSAO_INSUFICIENTE`) → histórico RF12, painéis RF11/RF14;
- **6 · Documentos** (RF09 upload/download, RF15 validação do gerenciador, RN03/RN11) e
  **7 · Notificações** (RF17 inbox por transição de status, marcar-lida idempotente);
- Environment **dev (compose + seed)** com `baseUrl=http://localhost:8080` e os IDs do seed
  (usuários 1–3, programa 1, editais 1–4 — ajuste os valores se o banco já tiver dados;
  os IDs sempre aparecem no log do seed); ids de submissão/documento/notificação criados na
  demo são anotados nas variáveis durante a execução;
- Em cada request, a **descrição indica o status esperado** e o contrato D2 (`{status, erro, mensagem}`).

Roteiro guiado de apresentação: **`docs/demo-checkpoint3.md`** (< 10 min).

### 6.1 Contratos novos (Issues 5 e 6)

| Rota | Verbo | Status |
|---|---|---|
| `/api/submissoes` | POST | 201+Location / 409 `SUBMISSAO_DUPLICADA` / 400 `ORIENTADOR_INVALIDO` |
| `/api/submissoes/minhas` | GET | 200 (RF11, header D1) |
| `/api/submissoes/{id}` | GET / PUT | 200 / 404 (RN06: dono ou gerenciador) / 409 `STATUS_NAO_EDITAVEL` (RN03) |
| `/api/submissoes/{id}/enviar` | POST | 200 RECEBIDA+protocolo / 409 `FORA_DO_PRAZO` (RN05), `ENVIO_INCOMPLETO` (RN12), `TRANSICAO_INVALIDA` |
| `/api/submissoes/{id}/historico` | GET | 200 timeline RF12 / 404 |
| `/api/submissoes/{id}/status` | PATCH | 200 (RF16, exige GERENCIADOR §9.2) / 400 `MOTIVO_OBRIGATORIO` (RN04), `PERMISSAO_INSUFICIENTE` / 409 `TRANSICAO_INVALIDA` |
| `/api/gerenciador/submissoes?status=&editalId=&programaId=` | GET | 200 Page (RF14) |
| `/api/submissoes/{id}/documentos` | POST / GET | 201+Location Multiparte (RF09) / 400 `ARQUIVO_INVALIDO`, `ARQUIVO_MUITO_GRANDE` (>5MB), `DESCRICAO_OBRIGATORIA` (RN11) / 409 `STATUS_NAO_EDITAVEL` (RN03) |
| `/api/documentos/{id}/download` | GET | 200 `application/pdf` / 404 |
| `/api/documentos/{id}` | DELETE | 204 (RN03) / 409 / 404 |
| `/api/documentos/{id}/status` | PATCH | 200 validação RF15 (GERENCIADOR §9.2) / 400 `OBSERVACAO_OBRIGATORIA` |
| `/api/notificacoes?somenteNaoLidas=` | GET | 200 inbox RF17 (D1) |
| `/api/notificacoes/{id}/lida` | PATCH | 200 idempotente / 404 |

Requisito: app no ar com o profile `dev` (passo 2) e o `docker compose up -d`.

### Dados do seed (contrato público para as Issues 2–6)

| Dado | Valor |
|---|---|
| Usuários | `aluno@upe.br` / `professor@upe.br` / `gerenciador@upe.br` (header `X-Usuario-Id` — D1) |
| Programa | "Programa de Iniciacao Cientifica (PIBIC)" — janela aberta (aparece em `/api/programas/abertos`) |
| Edital A | `08/2026` — janela aberta, 2 perguntas (1 obrigatória), 2 exigências **opcionais** → fluxo feliz (Issue 5) |
| Edital B | `09/2026` — janela aberta, 1 pergunta obrigatória, exigências **obrigatórias** → RN12 (Issue 6) |
| Edital C | `07/2025` — janela **encerrada** → RN05 `FORA_DO_PRAZO` 409 (Issue 5) |
| Edital D | `10/2026` — aberto, sem formulário → infra da Issue 4 (perguntas/exigências/duplicata 409) |
| Modalidades | Monitoria (edital `11/2026`), Extensão (`12/2026`), Auxílio Permanência (`13/2026`) e Apoio a Pesquisa (`14/2026`) — 1 programa + 1 edital **por categoria**, janelas abertas, exigências opcionais (fluxo ponta a ponta sem anexos) |

Os IDs exatos são impressos no log do seed — em banco limpo: usuários 1, 2, 3; programas 1–5; editais 1–8 (sequência IDENTITY por tabela).

---

## 🔐 Checkpoint 4 — Segurança e tratamento de erros

Autenticação por **sessão (cookie `SESSION`, HttpOnly, SameSite=Lax)** com Spring Security, autorização por papel (`ROLE_ALUNO`, `ROLE_PROFESSOR`, `ROLE_GERENCIADOR` via `@PreAuthorize`), validação declarativa (Bean Validation) e tratamento centralizado de erros no formato `{status, erro, mensagem}`.

### Como subir

```bash
docker compose up -d                                     # PostgreSQL
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev    # app + seed (porta 8080)
```

### Credenciais do seed (somente desenvolvimento)

| Perfil | E-mail | Senha |
|---|---|---|
| ALUNO | `aluno@upe.br` | `aluno@123` |
| PROFESSOR | `professor@upe.br` | `professor@123` |
| GERENCIADOR | `gerenciador@upe.br` | `gerenciador@123` |

### Evidência e roteiro de demo

- **Coleção Insomnia:** `docs/insomnia/sgba-checkpoint4.insomnia.json` — pasta *8 · Segurança e erros*, 26 requests com o status esperado no nome (401, 403, 400, 404, 409, upload, PDF, CSV). Rode na ordem 01→26.
- **Roteiro (≤ 6 min):** [`docs/demo-checkpoint4.md`](docs/demo-checkpoint4.md) — login errado/certo, rota de gerenciador como aluno (403), payload inválido (400), rota inexistente (404), upload grande (400) e **plano B** com `./mvnw test` (H2, sem Docker).

| Status | Prova | Exemplo |
|---|---|---|
| 401 | autenticação | `GET /api/auth/me` sem cookie → `NAO_AUTENTICADO` |
| 403 | autorização | `GET /api/gerenciador/submissoes` como aluno → `PERMISSAO_INSUFICIENTE` |
| 400 | dado inválido | `POST /api/submissoes` com `{}` → `VALIDACAO_FALHOU` (lista os campos) |
| 409 | regra de negócio | `enviar` em edital encerrado → `FORA_DO_PRAZO` |

## 🎬 Checkpoint 5 — Fluxos ponta a ponta e evidências (Issue #24)

A prova de que o front (gerado com IA) está **integrado ao back real** e de que os
fluxos do Figma funcionam **do login ao retorno da decisão**.

### Como subir back + front juntos

```bash
docker compose up -d                                      # PostgreSQL (profile dev)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev     # back (porta 8080, aplica o seed)
cd ../sgba-frontend/frontend && npm run dev               # front (http://localhost:5173, proxy /api → :8080)
```

### Como rodar os scripts de e2e

Com o back no ar e o banco limpo (seed aplicado):

```bash
./docs/e2e/e2e-aluno.sh          # 14 passos: login → candidatura → envio (protocolo) → notificações → PDF
./docs/e2e/e2e-gerenciador.sh    # 11 passos: painel → validação de documento → decisões (RF16/RN04) → CSV → notificação
```

Cada script imprime o status HTTP de cada passo e termina com `OK` (exit 0);
qualquer passo errado **falha com mensagem clara** (`set -euo pipefail`).

> **Não são idempotentes (RN08 — 1 inscrição por edital por aluno):** para rodar o
> `e2e-aluno.sh` de novo do início, recarregue o seed:
> `docker compose down -v && docker compose up -d` e reinicie o back.
> O `e2e-gerenciador.sh` precisa de uma submissão em `RECEBIDA` — rode o do aluno antes.

### Evidências

| Evidência | Onde |
|---|---|
| Roteiro de navegação no navegador (rotas reais, passo a passo) | [`docs/e2e/demo-front.md`](docs/e2e/demo-front.md) |
| Matriz que mapeia os 4 critérios do cp5 para arquivos | [`docs/e2e/matriz-evidencias.md`](docs/e2e/matriz-evidencias.md) |
| 18 capturas de tela reais dos dois fluxos (front 5173 ↔ back 8080) | `docs/e2e/imagens/` (`01-login.png` … `18-notificacao-decisao.png`) |
| Gravação dos dois fluxos (3–5 min) | `docs/e2e/video/` (**pendente** antes da entrega final — ver matriz) |
| PDFs para anexar durante a demo manual | `docs/e2e/tmp/` |
| "O que acontece quando dá errado" (sessão expirada, payload inválido) | seção final do [`demo-front.md`](docs/e2e/demo-front.md) |

## 📌 Sobre

O SGBA é um projeto acadêmico voltado ao desenvolvimento de uma solução para gerenciamento de bolsas e auxílios no contexto da Universidade de Pernambuco (UPE).

O desenvolvimento é orientado por requisitos funcionais e não funcionais e por uma modelagem de dados previamente definida.

**Projeto:** Sistema de Gerenciamento de Bolsas e Auxílios da UPE (SGBA).

**Instituição:** Universidade de Pernambuco (UPE).

**Área:** Desenvolvimento de Software / Engenharia de Software.


### Dados do seed (ambiente de desenvolvimento)

O seed é executado automaticamente quando a aplicação inicia com o
profile `dev`, desde que ainda não existam usuários cadastrados no banco.

#### Credenciais de demonstração

| Perfil | E-mail | Senha |
|---|---|---|
| ALUNO | `aluno@upe.br` | `aluno@123` |
| PROFESSOR | `professor@upe.br` | `professor@123` |
| GERENCIADOR | `gerenciador@upe.br` | `gerenciador@123` |

**Segurança:** as senhas são armazenadas no banco utilizando BCrypt.
As credenciais acima são exclusivamente para desenvolvimento e demonstração.
Não devem ser utilizadas em produção.

Exemplo de login (devolve `200` e o cookie `SESSION`):

```bash
curl -i -X POST http://localhost:8080/api/auth/login   -H 'Content-Type: application/json'   -d '{"email":"aluno@upe.br","senha":"aluno@123"}'
```

#### Dados acadêmicos criados

| Dado | Valor |
|---|---|
| Aluno | Maria da Silva |
| Professor | Marcos Peres |
| Gerenciador | Gerente Gestor |
| Programa | Programa de Iniciacao Cientifica (PIBIC) |
| Edital A | 08/2026 — janela aberta |
| Edital B | 09/2026 — janela aberta |
| Edital C | 07/2025 — janela encerrada |
| Edital D | 10/2026 — janela aberta |
| Modalidades | Monitoria (11/2026), Extensão (12/2026), Auxílio (13/2026), Apoio a Pesquisa (14/2026) — janelas abertas |

Os IDs exatos são impressos no log de inicialização do seed.
Em um banco limpo, os usuários começam com IDs 1, 2 e 3,
o programa com ID 1 e os editais com IDs 1 a 8.

Para executar o seed, inicie a aplicação com o profile `dev`.


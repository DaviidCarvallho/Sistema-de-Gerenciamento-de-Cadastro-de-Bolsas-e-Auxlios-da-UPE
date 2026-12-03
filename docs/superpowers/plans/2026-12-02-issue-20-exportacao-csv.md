# Issue #20 — Exportação CSV de submissões filtradas (RF18) — Plano de Implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `GET /api/gerenciador/submissoes/exportar-csv` gera, sob demanda, o CSV (11 colunas fixas do RF18, separador `;`) das submissões que casam com os **mesmos filtros** do painel do gerenciador, reutilizando a query `filtrar` existente e o snapshot RN09.

**Architecture:** Novo pacote `csv/` (dono exclusivo da issue): `SubmissaoCsvService` busca as submissões via `SubmissaoRepository.filtrar(status, editalId, programaId, Pageable.unpaged())` (a MESMA query do painel — zero divergência) e monta o CSV à mão (StringBuilder, escape padrão, BOM UTF-8, CRLF). Controller novo `SubmissaoExportController` com `@PreAuthorize("hasRole('GERENCIADOR')")` — sem sessão → 401 (SecurityConfig), sessão de aluno → 403 (handler AccessDeniedException existente).

**Tech Stack:** Java 21, Spring Boot 4.1.2. **CSV manual (`StringBuilder` + escape), zero dependência nova** — decisão do time registrada na issue (Apache Commons CSV descartado: para 11 colunas fixas não compensa). Separador `;` abre direto no Excel pt-BR.

**Spec:** Issue #20 (GitHub) + `requisitos.md` RF18 (citado na issue) + decisões D1/D2/D4 + RN09.

## Decisões registradas (rulings do plano)

1. **11 colunas (decisão do humano):** `protocolo; nome; matricula; curso_momento; cra_momento; periodo_momento; programa; edital; orientador; status; data_envio` — o edital é **uma** coluna `numero/ano` (ex.: `T2026-01/2026`), conforme a citação do RF18 e o critério de aceite "11 colunas".
2. **Autorização por sessão, não por header:** o critério "com sessão de aluno → 403" exige checagem pela sessão → `@PreAuthorize` no controller novo (infra já existente: `@EnableMethodSecurity` + `SgbaUserDetailsService` (`ROLE_GERENCIADOR`) + handler de `AccessDeniedException` → 403 `PERMISSAO_INSUFICIENTE`). Não toca `config/**` nem arquivos da #16; nota de coordenação vai no PR.
3. **Filtro `q` (busca por nome/protocolo):** o painel de hoje **não tem** `q` (nem controller, nem service, nem query). Alterar `SubmissaoRepository.filtrar` é **proibido** pela issue e criar segunda query fere o mandato "mesma query, sem divergência" → o endpoint **aceita `?q=` e ignora** (com comentário no código), documentado no PR; quando o painel ganhar busca (#16/#23), o export passa a filtrar junto. Silenciosamente ignorar é melhor que 400: o botão do front não quebra.
4. **Formato dos valores:** `data_envio` = `dd/MM/yyyy HH:mm`; `cra_momento` com **vírgula decimal** (`8,50` — abre como número no Excel pt-BR, racional do separador `;` na issue); célula vazia para nulos (rascunho sem protocolo/snapshot) — é relatório de dados, não texto de exibição.
5. **Escape + CSV injection:** valor com `;`, `"`, `\n` ou `\r` → entre aspas com `"` dobrado; valor que **começa** com `=`, `+`, `-`, `@` → prefixado com `'` (defesa padrão OWASP contra fórmula do Excel).
6. **Ordenação das linhas:** ordem natural da query (sem sort explícito) — o critério é "mesmas linhas que o painel para o mesmo filtro", não ordem específica.

## Global Constraints

- **Branch:** `feature/issue-20-exportacao-csv` (1 issue = 1 PR).
- **Commits:** estilo do repo (`feat(csv): ...`), sem trailers de IA.
- **Arquivos exclusivos:** `csv/**` · `controller/SubmissaoExportController.java` · `src/test/**/SubmissaoExportTest.java` + `src/test/**/SubmissaoCsvServiceTest.java` · `docs/superpowers/plans/...` (plano).
- **NÃO tocar:** `controller/SubmissaoController.java`, `controller/GerenciadorController.java`, `repository/SubmissaoRepository.java` (reaproveitar `filtrar`, não alterá-la), **`pom.xml`** (PR #35 da #19 ainda aberto), `config/**`, `dto/**`, `entity/**`, `service/**`.
- **D2:** status inválido (`?status=LIXO`) → 400 `ARGUMENTO_INVALIDO` — já tratado pelo `MethodArgumentTypeMismatchException` handler (sem código novo).
- **Sem paginação no export:** `Pageable.unpaged()` na mesma `filtrar` — exporta tudo que casa.
- **Sem persistência:** CSV em memória por request.
- Java 21; estilo do repo: Javadoc pt-BR citando regra/issue; Lombok `@RequiredArgsConstructor`.
- Maven: `JAVA_HOME=/home/mleal/.vscode/extensions/redhat.java-1.58.0-linux-x64/jre/25.0.4.1-linux-x86_64` (ruling de ambiente da #19 — JDK do sistema não tem `javac`).

## Review Focus

1. **Rascunho no export (snapshot nulo):** protocolo/dataEnvio/cra/periodo nulos → **células vazias**, nunca NPE nem "lixo". Pinned: unit `SubmissaoCsvServiceTest` (linha de rascunho) + API (export sem filtro inclui rascunho).
2. **Valores com `;` / `"` / quebra de linha:** aspas + `"` dobrado, valor íntegro no CSV. Pinned: unit (`escapar`/linha) + API (nome do orientador com especiais).
3. **Ordem e contagem das colunas:** 11 na ordem do RF18, cabeçalho fixo — primeira linha do CSV exata. Pinned: unit (cabeçalho) + API.
4. **Mesma query do painel:** para o mesmo filtro, export == painel (quantidade e protocolos). Pinned: API (`linhasBatemComOPainelMesmoFiltro`).
5. **CRA congelado (RN09):** mudar o CRA do aluno depois do envio não muda o CSV. Pinned: API (`provaRN09CraCongelado`).

---

### Task 1: `csv/SubmissaoCsvService` — montagem do CSV (pura) com testes unitários

**Files:**
- Create: `src/main/java/br/edu/upe/sgba/csv/SubmissaoCsvService.java`
- Test: `src/test/java/br/edu/upe/sgba/csv/SubmissaoCsvServiceTest.java`

**Interfaces:**
- Consumes: `SubmissaoRepository.filtrar(StatusSubmissao, Long, Long, Pageable)` (existente, intocado), entidades `Submissao`/`Usuario`/`Aluno`/`Edital`/`ProgramaBolsa` (POJOs).
- Produces (consumidos pela Task 2): `public byte[] exportar(StatusSubmissao status, Long editalId, Long programaId)` (`@Transactional(readOnly = true)`; BOM EF BB BF + UTF-8); package-private static `String montarCsv(List<Submissao>)` e `static String escapar(String)` (testes unitários diretos); constante `CABECALHO` (11 colunas).

- [ ] **Step 1: Write the failing test — `SubmissaoCsvServiceTest`** (JUnit puro, POJOs, sem Spring/mocks)

Testes:
- `escapaSeparadorAspasEQuebraDeLinha`: `escapar("a;b")` → `"a;b"` (com aspas); `escapar("di\"xo")` → `"di""xo"`; `escapar("linha1\nlinha2")` → com aspas; `escapar("simples")` → `simples` (sem aspas); `escapar("")` e `escapar(null)` → vazio.
- `prefixaFormulaInjetavel`: `escapar("=SOMA(1)")` → `'=SOMA(1)`; idem `+`, `-`, `@`.
- `cabecalhoCom11ColunasNaOrdemDoRf18`: `montarCsv(List.of())` → primeira linha exatamente `protocolo;nome;matricula;curso_momento;cra_momento;periodo_momento;programa;edital;orientador;status;data_envio`; linhas separadas por CRLF.
- `linhaMapeiaCamposEOrdenaColunas`: submissão completa (aluno `Usuario` com `Aluno` perfil de matrícula, edital `T2026-01`/2026, programa, orientador, snapshots `8.50`/6/curso/unidade, protocolo `#2026-0001`, dataEnvio `2026-03-10T14:30`) → linha com: `#2026-0001`, nome, matrícula, curso do **snapshot**, `8,50`, `6`, programa, `T2026-01/2026`, orientador, `RECEBIDA`, `10/03/2026 14:30` — nessa ordem, separados por `;`.
- `rascunhoGeraCelulasVaziasSemNpe`: submissão RASCUNHO (protocolo/snapshots/dataEnvio/orientador/perfil nulos) → linha com células vazias nas posições correspondentes; nome do aluno presente; status `RASCUNHO`.

- [ ] **Step 2: Run to verify it fails** — `./mvnw test -Dtest=SubmissaoCsvServiceTest` → FAIL (classe não existe).

- [ ] **Step 3: Implement `SubmissaoCsvService`** — constantes de cabeçalho/formato; `escapar(String)` (regra do Global Constraints item 5); `montarCsv(List<Submissao>)` (mapeia 11 colunas; nulos → vazio; CRA `.replace('.', ',')`; edital `numero + "/" + ano`); `exportar(...)` → `filtrar(..., Pageable.unpaged())` + `montarCsv` + BOM `EF BB BF` + UTF-8.

- [ ] **Step 4: Run to verify it passes** — `./mvnw test -Dtest=SubmissaoCsvServiceTest` → PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/br/edu/upe/sgba/csv src/test/java/br/edu/upe/sgba/csv
git commit -m "feat(csv): serviço de exportação CSV das submissões (RF18, Issue #20)"
```

---

### Task 2: `SubmissaoExportController` + testes de API

**Files:**
- Create: `src/main/java/br/edu/upe/sgba/controller/SubmissaoExportController.java`
- Test: `src/test/java/br/edu/upe/sgba/controller/SubmissaoExportTest.java`

**Interfaces:**
- Consumes: `SubmissaoCsvService.exportar` (Task 1).
- Produces (consumidos pelo teste/front): rota `GET /api/gerenciador/submissoes/exportar-csv?status=&editalId=&programaId=&q=` → 200 `text/csv;charset=UTF-8` + `Content-Disposition: attachment; filename="submissoes-yyyy-MM-dd.csv"`; 400 filtro inválido; 401 sem sessão; 403 sessão de aluno.

- [ ] **Step 1: Write the failing API tests — `SubmissaoExportTest`**

`@SpringBootTest(RANDOM_PORT)` + `@ActiveProfiles("test")` + `AuthTestSupport` (mesmo padrão das issues 5/#19; helpers: programa via `TransactionTemplate`, edital via API, aluno com perfil via `POST /api/alunos`, professor, rascunho + termo + respostas + envio via API com header D1). Helper `celulasDaLinha(linha)` — parser mínimo de CSV com aspas para asserções.

Testes:
1. `gerenciadorExportaCsv`: fluxo completo (envio com orientador e perguntas respondidas) → 200; `Content-Type` começa com `text/csv` e contém `UTF-8`; `Content-Disposition` contém `attachment` e filename `submissoes-<data-de-hoje>.csv`; corpo começa com BOM `EF BB BF`; primeira linha == cabeçalho exato; linha de dados com as 11 células (parser) — protocolo, nome, matrícula, curso snapshot, `8,50`, `6`, programa, `X/AAAA`, orientador, `RECEBIDA`, data `dd/MM/yyyy HH:mm`.
2. `linhasBatemComOPainelMesmoFiltro`: duas submissões enviadas (editais distintos, mesmo programa) + GET exportar `?editalId=` e `?status=&editalId=` → total de linhas de dados == `totalElements` do painel (`GET /api/gerenciador/submissoes?...`) e mesmos protocolos.
3. `provaRN09CraCongelado`: aluno CRA 8.50 → envio → `PUT /api/alunos/{id}` com `craAtual 9.90` → export → contém `8,50` e **não** contém `9,90`/`9.90`.
4. `statusInvalidoRecebe400`: `?status=LIXO` → 400 D2 `ARGUMENTO_INVALIDO`.
5. `semSessaoRecebe401`: RestTestClient anônimo → 401.
6. `sessaoAlunoRecebe403`: `AuthTestSupport.clienteAutenticado(porta, ctx, FuncaoUsuario.ALUNO)` → 403.
7. `escapaValoresEspeciais`: orientador com nome `Gerente "X"; Jr.` e aluno com `\n` no nome → célula parseada mantém o valor íntegro (aspas + `"` dobrado).
8. `rascunhoApareceSemFiltroSemNpe`: rascunho sem envio + export sem filtros → linha presente com células vazias (cobre o Review Focus 1 ponta a ponta).

- [ ] **Step 2: Run to verify the new behaviors fail** — `./mvnw test -Dtest=SubmissaoExportTest` → testes 1, 2, 3, 7, 8 FAIL (rota não mapeada); 4, 5, 6 podem passar antes (404 D2 de rota inexistente / 401 do SecurityConfig / 403 só com o endpoint novo — se 403 falhar por 404, é o RED esperado). Guardrails: 4, 5.

- [ ] **Step 3: Implement `SubmissaoExportController`**

`@RestController @RequestMapping("/api/gerenciador")` (arquivo **novo**): `@GetMapping(value = "/submissoes/exportar-csv", produces = "text/csv")` + `@PreAuthorize("hasRole('GERENCIADOR')")` (ruling 2); params `status`, `editalId`, `programaId` (`required = false`) e `q` **aceito e ignorado** com comentário (ruling 3); 200 com `Content-Disposition: attachment; filename="submissoes-yyyy-MM-dd.csv"` e `Content-Type: text/csv;charset=UTF-8`. Sem header `X-Usuario-Id` (identidade = sessão).

- [ ] **Step 4: Run to verify all pass** — `./mvnw test -Dtest=SubmissaoExportTest` → PASS (8 testes).

- [ ] **Step 5: Commit**

```bash
git add src/main/java/br/edu/upe/sgba/controller/SubmissaoExportController.java src/test/java/br/edu/upe/sgba/controller/SubmissaoExportTest.java
git commit -m "feat(csv): rota GET /api/gerenciador/submissoes/exportar-csv (RF18, Issue #20)"
```

---

### Task 3: Verificação final (suite completa)

**Files:** nenhum novo (ajustes, se houver, nos arquivos das Tasks 1/2).

- [ ] **Step 1: Suite completa verde** — `./mvnw test` → BUILD SUCCESS (nada quebrado).
- [ ] **Step 2: Conferência item a item dos critérios de aceite da issue** (apontando o teste de cada item).
- [ ] **Step 3: Commit de ajustes, se houver**.

## Fora do escopo (da issue)

XLSX/JSON · export assíncrono · métricas agregadas · integração do botão no front (Issue #23) · busca `q` real (aguarda o painel ganhar busca — ruling 3).

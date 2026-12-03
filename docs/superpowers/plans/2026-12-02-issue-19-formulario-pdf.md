# Issue #19 — PDF do formulário de inscrição em runtime (RF10/RNF05) — Plano de Implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `GET /api/submissoes/{id}/formulario-pdf` gera, sob demanda, o PDF do formulário de inscrição a partir da `Submissao` + snapshot `*_momento` (RN09) + respostas na ordem de `ordemExibicao`, com acesso dono/gerenciador reutilizando a RN06 existente.

**Architecture:** Novo pacote `pdf/` (dono exclusivo da issue): `FormularioDados` (record — dados consolidados, sem entidades LAZY), `FormularioPdf` (record — conteúdo + nome do arquivo), `FormularioPdfRenderer` (template OpenPDF, puro) e `FormularioPdfService` (orquestra autorização via `SubmissaoService.detalhe`, monta dados, delega ao renderer). Controller novo `FormularioPdfController` (arquivo separado do `SubmissaoController`, que é da Issue #16).

**Tech Stack:** Java 21, Spring Boot 4.1.2, **OpenPDF 2.2.2** (`com.github.librepdf:openpdf` — LGPL/MPL, sem o problema de licença do iText 2.x AGPL / iText 5+ comercial; é a "escolha padrão" da issue). PDF gerado em memória (`ByteArrayOutputStream`), sem persistência.

**Spec:** Issue #19 (GitHub) + `docs/auditoria-checkpoint3-final.md` (RN09) + `docs/decisoes-checkpoint3.md` (D1, D2).

## Global Constraints

- **Branch:** `feature/issue-19-formulario-pdf` (já criada). 1 issue = 1 branch = 1 PR.
- **Commits:** estilo do repo (`feat(pdf): ...`), sem trailers de IA (`AGENTS.md` — hook bloqueia).
- **Arquivos exclusivos desta issue:** `pom.xml` (só a dependência), `pdf/**`, `controller/FormularioPdfController.java`, `src/test/**/FormularioPdf*Test.java` (e `FormularioDadosTest`/`FormularioPdfRendererTest`).
- **NÃO tocar:** `controller/SubmissaoController.java`, `service/SubmissaoService.java`, `config/**`, `dto/**`, `entity/**`, `repository/**`.
- **D1:** usuário corrente no header `X-Usuario-Id` (mesmo padrão do `SubmissaoController`); **sem `@PreAuthorize`** (RBAC por rota é da Issue #16). Sem sessão → 401 já garantido por `SecurityConfig` (`anyRequest().authenticated()`).
- **D2:** erros via `RecursoNaoEncontradoException` → 404 `{status, erro: RECURSO_NAO_ENCONTRADO, mensagem}` — já tratado pelo `GlobalExceptionHandler`; nada novo.
- **RN06 (reutilizar, não duplicar):** `FormularioPdfService` chama `SubmissaoService.detalhe(id, usuarioId)` (público) para 404-se-inexistente + 404-se-não-dono/gerenciador. `buscar`/`assegurarVisibilidade` são package-private — não reinvenci-los.
- **RN09 (prova obrigatória):** o PDF usa **apenas** os campos congelados `submissao.{curso,periodo,cra,unidade}Momento` — nunca o perfil atual do aluno. Rascunho (sem snapshot) → valores "—", não NPE.
- **Respostas:** ordenadas por `pergunta.ordemExibicao` (não pela ordem de inserção); submissão sem respostas → PDF sem o bloco de respostas (não é erro).
- **Não gravar nada no banco:** PDF em memória, gerado a cada request.
- Java 21; estilo do repo: Javadoc pt-BR citando regra/issue; Lombok `@RequiredArgsConstructor` para DI.

## Review Focus

1. **Snapshot nulo (rascunho):** protocolo/dataEnvio/snapshot inexistentes → o PDF mostra "—" em vez de estourar NPE. Pinned: unit `FormularioPdfRendererTest` (campos ausentes) + API teste do rascunho.
2. **Resposta multi-linha:** `respostaTexto` com `\n` não pode quebrar a geração nem sumir da extração. Pinned: unit `FormularioPdfRendererTest` (texto com quebra de linha).
3. **Ordem de inserção ≠ ordemExibicao:** perguntas criadas fora de ordem (2 antes de 1) devem aparecer na ordem de exibição. Pinned: unit `FormularioDadosTest` + API (ordem).
4. **Acentos (pt-BR):** nome/enunciado com acentos deve round-tripar na extração de texto. Pinned: unit `FormularioPdfRendererTest` (nome acentuado).
5. **Mudança de CRA após envio (RN09):** atualizar o perfil do aluno e baixar de novo → CRA do PDF continua o do snapshot. Pinned: API (prova do RN09).

---

### Task 1: Dependência OpenPDF + camada `pdf/` pura (dados + renderer) com testes unitários

**Files:**
- Modify: `pom.xml` (adicionar dependência)
- Create: `src/main/java/br/edu/upe/sgba/pdf/FormularioDados.java`
- Create: `src/main/java/br/edu/upe/sgba/pdf/FormularioPdfRenderer.java`
- Test: `src/test/java/br/edu/upe/sgba/pdf/FormularioDadosTest.java`
- Test: `src/test/java/br/edu/upe/sgba/pdf/FormularioPdfRendererTest.java`

**Interfaces:**
- Consumes: entidades `Submissao`, `Aluno`, `RespostaSubmissao` (POJOs Lombok — construíveis manualmente no teste).
- Produces (usados pela Task 2):
  - `FormularioDados.de(Submissao s, Aluno perfil, List<RespostaSubmissao> respostas) -> FormularioDados` (ordena respostas por `getPergunta().getOrdemExibicao()`; campos null preservados)
  - `FormularioDados.RespostaLinha(String enunciado, String respostaTexto)` (nested record)
  - `FormularioPdfRenderer.render(FormularioDados d) -> byte[]` (PDF válido, começa com `%PDF-`)
- Campos do record `FormularioDados`: `protocolo, dataEnvio, status, tituloProjeto, projetoResumo, planoTrabalho, alunoNome, alunoEmail, alunoMatricula, cursoMomento, periodoMomento, craMomento, unidadeMomento, editalNumero, editalAno, programaTitulo, orientadorNome, respostas(List<RespostaLinha>)`.

- [ ] **Step 1: pom.xml — dependência (com comentário citando a issue)**

```xml
<!-- Issue #19: geração do formulário de inscrição em PDF (RF10/RNF05). OpenPDF 2.2.2 (LGPL/MPL). -->
<dependency>
    <groupId>com.github.librepdf</groupId>
    <artifactId>openpdf</artifactId>
    <version>2.2.2</version>
</dependency>
```

- [ ] **Step 2: Write the failing test — `FormularioDadosTest` (assembly e ordem)**

Testes (JUnit puro, sem Spring; monta POJOs com setters):
- `ordenaRespostasPorOrdemExibicao`: submissão com respostas inseridas fora de ordem (pergunta B ordem 2 antes da pergunta A ordem 1) → `dados.respostas()` traz enunciado de A antes de B.
- `mapeiaCamposDaSubmissao`: snapshot (`cursoMomento="Sistemas"`, `craMomento=8.5`...), edital (numeroEdital/ano/programa.titulo), aluno (nome/email via `s.getAluno()`, matrícula via `perfil`), orientador e protocolo aparecem nos campos correspondentes.
- `aceitaPerfilEOrientadorNulos`: perfil null → matrícula null; orientador null → orientadorNome null (sem NPE).

- [ ] **Step 3: Run to verify it fails** — `./mvnw test -Dtest=FormularioDadosTest` → FAIL (classe não existe).

- [ ] **Step 4: Implement `FormularioDados` (record + factory estática `de`)** — monta os campos a partir de `s`, `perfil`, `s.getAluno()`, `s.getEdital()`, `s.getEdital().getPrograma()`, `s.getOrientador()`; ordena e mapeia as respostas para `RespostaLinha`.

- [ ] **Step 5: Run to verify it passes** — `./mvnw test -Dtest=FormularioDadosTest` → PASS.

- [ ] **Step 6: Write the failing test — `FormularioPdfRendererTest` (renderização)**

Testes (JUnit puro; extração de texto com o próprio OpenPDF — `PdfReader` + `com.lowagie.text.pdf.parser.PdfTextExtractor`, ajustar a assinatura exata da API 2.2.2):
- `geraPdfValidoComTodosOsBlocos`: bytes começam com `%PDF-`; texto extraído contém: nome do aluno (com acento, ex. "Conceição"), matrícula, `cursoMomento`, "8.50" (CRA via `toPlainString`), unidade, numeroEdital+ano, programaTitulo, título do projeto, resumo, plano, orientador, protocolo `#2026-0001`, status e data de envio formatada (`dd/MM/yyyy HH:mm`).
- `ordemDosBlocos`: índice do enunciado da resposta de ordem 1 < índice do de ordem 2.
- `camposAusentesViramTracoSemNpe`: dados com nulls (protocolo, dataEnvio, snapshot, orientador, matrícula) e lista de respostas vazia → contém "—"; não contém título do bloco de respostas; gera `%PDF-`.
- `respostaComQuebraDeLinha`: `respostaTexto` "primeira linha\nsegunda linha" → extração contém as duas partes.

- [ ] **Step 7: Run to verify it fails** — `./mvnw test -Dtest=FormularioPdfRendererTest` → FAIL (classe não existe).

- [ ] **Step 8: Implement `FormularioPdfRenderer.render`**

Estrutura dos blocos (OpenPDF `Document`/`PdfWriter` sobre `ByteArrayOutputStream`, A4, Helvetica):
1. Cabeçalho: "Universidade de Pernambuco (UPE)" / "SGBA — Sistema de Gestão de Bolsas Acadêmicas" / "Formulário de Inscrição" / "Edital nº {numero}/{ano} — {programaTitulo}".
2. "Dados do aluno": nome, e-mail, matrícula; snapshot rotulado como "no momento do envio": curso, período, CRA, unidade. Valor null → "—".
3. "Projeto": título, resumo, plano de trabalho, orientador (null → "—"), status.
4. "Respostas ao formulário" (só se `!respostas.isEmpty()`): para cada `RespostaLinha`, enunciado em negrito + resposta.
5. Rodapé: "Protocolo: {protocolo} — Enviado em {dataEnvio}" (null → "Protocolo: — ...").

- [ ] **Step 9: Run to verify it passes** — `./mvnw test -Dtest=FormularioPdfRendererTest` → PASS.

- [ ] **Step 10: Commit**

```bash
git add pom.xml src/main/java/br/edu/upe/sgba/pdf src/test/java/br/edu/upe/sgba/pdf
git commit -m "feat(pdf): renderer OpenPDF e dados consolidados do formulário (Issue #19)"
```

---

### Task 2: `FormularioPdfService` (RN06 reutilizada) + `FormularioPdfController` + testes de API

**Files:**
- Create: `src/main/java/br/edu/upe/sgba/pdf/FormularioPdf.java`
- Create: `src/main/java/br/edu/upe/sgba/pdf/FormularioPdfService.java`
- Create: `src/main/java/br/edu/upe/sgba/controller/FormularioPdfController.java`
- Test: `src/test/java/br/edu/upe/sgba/controller/FormularioPdfTest.java`

**Interfaces:**
- Consumes: `SubmissaoService.detalhe(Long, Long)` (RN06 pública, Task existente), `FormularioDados.de` + `FormularioPdfRenderer.render` (Task 1), `SubmissaoRepository`, `AlunoRepository`, `RespostaSubmissaoRepository`.
- Produces (consumidos pelo teste e pelo front): `FormularioPdfService.gerar(Long id, Long usuarioId) -> FormularioPdf`; `FormularioPdf(String nomeArquivo, byte[] conteudo)`; rota `GET /api/submissoes/{id}/formulario-pdf` com header `X-Usuario-Id` → 200 `application/pdf` + `Content-Disposition: attachment; filename="formulario-{protocolo}.pdf"` (rascunho: `formulario-rascunho-{id}.pdf`).

- [ ] **Step 1: Write the failing API tests — `FormularioPdfTest`**

`@SpringBootTest(RANDOM_PORT)` + `@ActiveProfiles("test")` + `AuthTestSupport` (mesmo padrão de `SubmissaoApiTest`; helpers: criar programa via `TransactionTemplate`, edital aberto via API, perguntas via `EntityManager` com `ordemExibicao` parametrizada, aluno com perfil via `POST /api/alunos`, professor via `POST /api/usuarios`, rascunho `POST /api/submissoes` + header, respostas `PUT /api/submissoes/{id}` + header, envio `POST /api/submissoes/{id}/enviar` + header). Helpers de extração: bytes → texto do PDF (OpenPDF) e extração de id do corpo JSON.

Testes:
1. `donoBaixaFormulario`: envio feito; `GET` com header do dono → 200, `Content-Type` application/pdf, `Content-Disposition` contém `formulario-#` e termina em `.pdf`, corpo começa com `%PDF-`, texto extraído contém protocolo + matrícula + nome do aluno.
2. `gerenciadorBaixaFormulario`: mesmo GET com header de um gerenciador → 200.
3. `outroAlunoRecebe404SemVazar`: header de outro aluno → 404 com corpo D2 `RECURSO_NAO_ENCONTRADO` (não 403).
4. `idInexistenteRecebe404D2`: id 999999 → 404 D2.
5. `semSessaoRecebe401`: `RestTestClient` anônimo (sem login) → 401.
6. `provaRN09CraCongelado`: aluno CRA 8.50 → envio → `PUT /api/alunos/{id}` com `craAtual 9.90` (mesmo payload da criação) → download → texto contém "8.50" e **não** "9.90".
7. `respostasNaOrdemDeExibicao`: perguntas criadas fora de ordem (2 antes de 1), respostas dadas, envio, download → índice do enunciado de ordem 1 < índice do de ordem 2.
8. `rascunhoSemRespostasGeraPdf`: GET do rascunho (sem respostas, sem perguntas) → 200, `%PDF-`, texto contém "RASCUNHO" e "—" (sem protocolo/snapshot), sem bloco de respostas.

- [ ] **Step 2: Run to verify the new behaviors fail** — `./mvnw test -Dtest=FormularioPdfTest` → os testes 1, 2, 6, 7, 8 FAIL (rota não mapeada → 404/401 indevidos); 3, 4, 5 podem passar antes da implementação (404 de rota inexistente é D2; 401 é do SecurityConfig) — são *guardrails* contra regressão, não prova da rota.

- [ ] **Step 3: Implement `FormularioPdf`, `FormularioPdfService` e `FormularioPdfController`**

- `FormularioPdf(String nomeArquivo, byte[] conteudo)` — record em `pdf/`.
- `FormularioPdfService` (`@Service`, `@RequiredArgsConstructor`, `@Transactional(readOnly = true)`):
  1. `submissoesServico.detalhe(id, usuarioId)` — **RN06 reutilizada** (404 inexistente / não dono-gerenciador); retorno do DTO é descartado (a regra é o efeito colateral desejado).
  2. `submissoes.findById(id)` → `RecursoNaoEncontradoException.porId("Submissao", id)` se ausente.
  3. `alunos.findById(s.getAluno().getId()).orElse(null)` (perfil p/ matrícula).
  4. `FormularioDados.de(s, perfil, respostasRepository.findBySubmissaoId(id))` → `renderer.render(dados)`.
  5. `nomeArquivo`: protocolo != null → `"formulario-" + protocolo + ".pdf"`; senão `"formulario-rascunho-" + id + ".pdf"`.
- `FormularioPdfController` (`@RestController @RequestMapping("/api/submissoes")`, arquivo **novo**): `@GetMapping(value = "/{id}/formulario-pdf", produces = APPLICATION_PDF_VALUE)` com `@RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId` → 200 com `Content-Disposition: attachment; filename="<nome>"` e corpo `application/pdf`. Sem `@PreAuthorize` (Issue #16).

- [ ] **Step 4: Run to verify all pass** — `./mvnw test -Dtest=FormularioPdfTest` → PASS (8 testes).

- [ ] **Step 5: Commit**

```bash
git add src/main/java/br/edu/upe/sgba/pdf src/main/java/br/edu/upe/sgba/controller/FormularioPdfController.java src/test/java/br/edu/upe/sgba/controller/FormularioPdfTest.java
git commit -m "feat(pdf): rota GET /api/submissoes/{id}/formulario-pdf com RN06 reutilizada (Issue #19)"
```

---

### Task 3: Verificação final (suite completa)

**Files:** nenhum novo (ajustes, se necessário, nos arquivos da Task 1/2).

- [ ] **Step 1: Suite completa verde** — `./mvnw test` → BUILD SUCCESS (nenhum teste existente quebrado).
- [ ] **Step 2: Conferência dos critérios de aceite da issue** — percorrer a checklist de aceite da issue 1 a 1 apontando o teste que cobre cada item.
- [ ] **Step 3: Commit de ajustes, se houver** (senão, nada a commitar).

## Fora do escopo (da issue)

Assinatura digital, armazenamento do PDF (banco/disco), PDF do edital (upload da Issue #4 do cp3), exportação em outros formatos, RBAC por rota (`@PreAuthorize` — Issue #16), troca do header `X-Usuario-Id` pelo usuário de sessão (Issue #16). Anotação para o front (padrão `fetch` + `blob` + `URL.createObjectURL`) vai no corpo do PR.

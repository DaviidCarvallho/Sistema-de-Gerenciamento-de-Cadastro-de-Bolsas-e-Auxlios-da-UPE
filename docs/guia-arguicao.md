# Guia de Arguição — SGBA (Checkpoint 5)

> Roteiro da apresentação (**≤ 12 min**) + perguntas prováveis do avaliador.
> Cada bloco cita o arquivo que sustenta a fala — **nenhum caminho quebrado**: revise este guia
> contra o repositório antes de apresentar.

**Antes de começar (checklist, ~10 min antes):**

1. Subir o sistema: `docker compose up -d` → `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`
   → no outro terminal, front `npm run dev` (seção "Como rodar" do `README.md`).
2. Abrir no navegador: login do front (`localhost:5173`) e coleção Insomnia (`docs/insomnia`).
3. Ter os arquivos abertos: `docs/arquitetura.md`, `docs/decisoes-checkpoint3.md` (D1–D9),
   `service/SubmissaoService.java`, `config/SecurityConfig.java`.

---

## Roteiro

### 0 · Contexto — 1 min

- Problema: candidaturas a bolsas/auxílios da UPE eram processo manual (papel/e-mail).
- 3 atores: **aluno** candidata; **professor** orienta (rotas já autorizadas, telas "em breve");
  **gerenciador** (PROPG) gere programas/editais e avalia.
- Escopo: back-end Spring Boot 4 com regras de negócio completas (RN01–RN12) + front React
  integrado à API real.

### 1 · Arquitetura — 2 min

- **Camadas** (`docs/arquitetura.md` §2): `controller` só HTTP (zero `if` de negócio — RNF02);
  `service` concentra as RN e transações; `repository` (Spring Data); `dto` records com
  Bean Validation — **entidades nunca saem da borda**; `exception` = contrato de erro D2;
  `config` = segurança + handler central + seed.
- **Fluxo de um request** (§3): o caminho de `POST /api/submissoes/{id}/enviar` — filtro de
  segurança → `@AuthenticationPrincipal` → `SubmissaoController.enviar` →
  `SubmissaoService.enviar` (RN05 janela → RN12 completude → RN09 snapshot → RN02 protocolo →
  RN07 histórico → RF17 notificação) → 200 com o protocolo. Mostre o diagrama no §3 e aponte
  os métodos reais em `SubmissaoService.java`.

### 2 · Modelagem — 1,5 min

- DER v3: `docs/der.dbml` (+ auditoria `docs/auditoria-entidades-der.md`).
- **2 decisões justificadas** (critério do cp2):
  1. `Aluno` 1:1 `Usuario` via `@MapsId` (mesma PK) — identidade de acesso separada do perfil
     acadêmico, sem FK circular;
  2. `Submissao` carrega o **snapshot do mérito** (`cursoMomento`, `craMomento`... — RN09):
     o PDF/CSV da avaliação registra o dado do **momento do envio**, não o atual do perfil.

### 3 · Regras de negócio — 2 min (3 demonstrações ao vivo, via Insomnia/curl)

| Demo | Chamada | Resultado |
|---|---|---|
| **RN08** duplicata | `POST /api/submissoes` 2× no mesmo edital | 2ª → **409 `SUBMISSAO_DUPLICADA`** |
| **RN05** prazo | `POST /api/submissoes/3/enviar` (edital 07/2025) | **409 `FORA_DO_PRAZO`** |
| **RN12** completude | enviar sem termo/anexos (edital B) | **409 `ENVIO_INCOMPLETO`** listando cada pendência |

- Onde vive cada uma: tabela RN → arquivo:método em `docs/arquitetura.md` §4 (mostrar a tabela).

### 4 · Segurança — 2 min

- **Sessão + cookie `HttpOnly`/`SameSite=Lax`** (Issue #14): o front não lê token; o navegador
  envia o cookie (`credentials: "include"`). `GET /api/auth/me` mantém a sessão no F5.
- **RBAC + matriz de rotas × papéis** (`docs/arquitetura.md` §5): mostrar **401 vs 403** —
  sem sessão em rota protegida → 401 D2; aluno em `GET /api/gerenciador/submissoes` → 403
  `PERMISSAO_INSUFICIENTE` (roteiro da Issue #18 em `docs/demo-checkpoint4.md`).
- **Fim do `X-Usuario-Id`** (Issue #16): identidade vem de `SgbaUserPrincipal`
  (`@AuthenticationPrincipal`) — header não autentica ninguém.
- **CSRF/CORS desligados — e por quê** (§5): front e back *same-origin* (proxy do Vite /
  rewrite do Render) + `SameSite=Lax` já cobrem; "em produção, com front em outro domínio,
  ligaríamos `CookieCsrfTokenRepository`".

### 5 · Front integrado — 2,5 min (Issue #24)

- Aluno: login → catálogo (dados do banco) → wizard → **Salvar rascunho** → anexo → envio →
  **protocolo `#2026-0001`** → Minhas Submissões (timeline + badge de notificações).
- Gerenciador: painel (paginação/filtros) → Avaliar (snapshot + documentos) → validar documento →
  decidir `PENDENTE_DOCUMENTOS` → aluno vê a notificação e resolve a pendência.
- Como o front consome a API: **camada `src/api/**` única** — telas importam `endpoints.ts`;
  `client.ts` centraliza `credentials: "include"`, `ApiError` (corpo D2) e o 401 → `/login`;
  proxy do Vite em dev, rewrite no Render (pergunta provável abaixo).
- Estados de carregamento/erro/vazio em todas as listas — é o que o avaliador vê quando a API demora.

### 6 · Ajuste ao vivo — 1 min (2 preparados, 1 principal + 1 reserva)

Os ajustes estão **commitados em branches** (não em `main` — o merge é feito na hora, se o
avaliador quiser). Mostrar o `git diff` e explicar **onde a regra mora**:

**A1 — principal: tamanho da `descricaoPersonalizada` (RN11)** — branch `feature/ajuste-a1-validacao`:

```bash
git checkout feature/ajuste-a1-validacao && git diff main -- src/main/java/br/edu/upe/sgba/service/DocumentoAnexoService.java
```

- O que demonstra: "a validação da RN11 mora no **service**" — para upload multipart não existe
  corpo JSON, então Bean Validation não atua no campo (`@RequestParam`); a regra vai no lugar
  certo (e o `DocumentoValidacaoRequest` do PATCH já tem `@Size` no DTO).
- Como verificar: `POST /api/submissoes/{id}/documentos` com `descricaoPersonalizada` de 1
  caractere → **400**; com ≥5 e ≤200 → 201.

**A2 — reserva: reabrir `INDEFERIDA → EM_ANALISE` (tabela RF16)** — branch `feature/ajuste-a2-transicao`:

```bash
git checkout feature/ajuste-a2-transicao && git diff main -- src/main/java/br/edu/upe/sgba/service/SubmissaoService.java
```

- O que demonstra: "a máquina de estados mora no **service**" — `TRANSICOES_PATCH` é a tabela
  única; `git diff` de ~1 linha + teste.
- Como verificar: `PATCH /api/submissoes/{id}/status` com `novoStatus=EM_ANALISE` numa submissão
  `INDEFERIDA` → **200** (antes era 409 `TRANSICAO_INVALIDA`); e `RASCUNHO → EM_ANALISE` continua **409**.

---

## Perguntas prováveis do avaliador — e onde está a resposta

| Pergunta | Resposta curta | Prova/arquivo |
|---|---|---|
| *Por que o `X-Usuario-Id` foi removido?* | O header era autorização pelo cliente — qualquer um se passava por gerenciador. A identidade agora vem da sessão (`SgbaUserPrincipal`) | `docs/arquitetura.md` §5; PR da Issue #16 |
| *Onde está a RN12?* | `SubmissaoService.coletarPendenciasDeEnvio` — a tabela RN→método aponta todas | `docs/arquitetura.md` §4 |
| *Como garante que o aluno não vê a submissão de outro?* | RN06: `assegurarVisibilidade` no service — não-dono recebe **404** (não vaza existência); teste do cp4 cobre | `SubmissaoService.detalhe`; teste `AutorizacaoApiTest` (Issue #17) |
| *Por que `ddl-auto=update` e não Flyway?* | D5 do cp3 — limite de escopo; `update` nunca derruba colunas; migrations seriam o próximo passo | `docs/decisoes-checkpoint3.md` D5 |
| *Por que sessão e não JWT?* | Sessão = invalidação imediata no logout (server-side) e cookie `HttpOnly` à prova de XSS; JWT traria statelessness que não precisamos (1 instância) + o risco de `localStorage` | trade-off discutido no §5 |
| *Como o front consome a API?* | `src/api/client.ts` (único `fetch`, `credentials: "include"`, `ApiError` D2, 401 → `/login`) + `endpoints.ts` por domínio; proxy do Vite `/api` → `:8080` em dev (same-origin: sem CORS, cookie sai junto) | PR da Issue #21; `docs/arquitetura.md` §1 |
| *Por que o protocolo é gerado no back e não no front?* | Precisa ser único e sequencial por ano com corrida controlada (`exists-check` + contador, D6) — frontend não pode garantir unicidade | `SubmissaoService.gerarProtocolo` |
| *O que acontece se dois enviarem ao mesmo tempo?* | `@Transactional` + unique `uk_aluno_edital` no banco (RN08) e `exists-check` do protocolo (RN02) — a barreira final é o banco | §4, constraints |

---

## Regras de ouro da apresentação

1. Não abrir arquivo que não abriu antes — ensaie os atalhos (`SubmissaoService.java`, `SecurityConfig.java`, `docs/arquitetura.md`).
2. Se um demo falhar na hora (ex.: rede), o plano B é a coleção Insomnia já gravada (Issues #17/#18) e a tabela de evidências da issue.
3. Termine sempre no fluxo **ponta a ponta** (aluno → gerenciador → notificação) — é o critério de maior peso.

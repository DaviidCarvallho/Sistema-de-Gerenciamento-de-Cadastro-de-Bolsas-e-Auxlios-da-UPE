# Roteiro de demonstração — Checkpoint 4 (SGBA) · Segurança e tratamento de erros

> Tempo total: **≤ 6 minutos**. Prova os dois critérios do cp4: **dado inválido** (400/409) e **acesso sem permissão** (401/403), mais o tratamento centralizado de erros.
> Fonte: coleção **`docs/insomnia/sgba-checkpoint4.insomnia.json`** (26 requests, status esperado no nome de cada um). Todo erro segue o formato D2: `{ "status": int, "erro": "CODIGO", "mensagem": "..." }`.
> Credenciais do seed (profile `dev`): `aluno@upe.br` / `aluno@123` · `professor@upe.br` / `professor@123` · `gerenciador@upe.br` / `gerenciador@123`.

## 0. Preparação · 1 min

```bash
docker compose down -v        # banco limpo (os ids do seed precisam bater com o environment)
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

No log, confira `[DevSeedData] Seed aplicado`. No Insomnia: *Import* → `docs/insomnia/sgba-checkpoint4.insomnia.json` → environment **`dev (seed — banco recém-criado)`** (`baseUrl=http://localhost:8080`).

> **Ordem importa:** rode a pasta **8 · Segurança e erros** de cima para baixo (01→26). O Insomnia guarda o cookie `SESSION` do último login; os três primeiros requests não enviam cookie de propósito.

## 1. Autenticação — login errado e certo · 1 min (requests 01–05)

| # | Request | Prova |
|---|---------|-------|
| 01 | `POST /api/auth/login` senha errada | **401** `CREDENCIAIS_INVALIDAS` — mensagem genérica (não revela se o e-mail existe) |
| 02 | `GET /api/auth/me` sem cookie | **401** `NAO_AUTENTICADO` |
| 03 | `GET /api/gerenciador/submissoes` sem sessão | **401** — *toda* rota exige sessão |
| 04 | `POST /api/auth/login` aluno | **200** + `Set-Cookie: SESSION=…; HttpOnly; SameSite=Lax` |
| 05 | `GET /api/auth/me` | **200** — usuário da sessão (`funcao: ALUNO`) |

*Fala:* sessão por cookie (Spring Security); senha em **BCrypt**; cookie `HttpOnly` (JavaScript não lê) e `SameSite=Lax`. CSRF desligado por decisão registrada no `SecurityConfig` (front e back *same-origin* pelo proxy do Vite).

## 2. Autorização — rota de gerenciador como aluno · 1 min (requests 06–08)

| # | Request | Prova |
|---|---------|-------|
| 06 | `GET /api/gerenciador/submissoes` **como aluno** | **403** `PERMISSAO_INSUFICIENTE` |
| 07 | `PATCH /api/submissoes/{id}/status` como aluno | **403** — aluno não decide candidatura |
| 08 | `POST /api/usuarios` como aluno | **403** — só o gerenciador cria contas |

*Fala:* `@PreAuthorize` por rota (`hasRole('GERENCIADOR')` etc.); o `X-Usuario-Id` **deixou de existir** — o usuário vem da sessão, não do cliente (`grep -rn "X-Usuario-Id" src/main` → vazio).

## 3. Validação — payload inválido · 1 min (requests 09–13, 22–23)

| # | Request | Prova |
|---|---------|-------|
| 09 | `POST /api/submissoes` com `{}` | **400** `VALIDACAO_FALHOU` — a `mensagem` lista os campos: *"O campo 'editalId' é inválido: O edital é obrigatório; O campo 'tituloProjeto' é inválido: …"* |
| 10 | `POST /api/submissoes` com `editalId: null` | **400** `VALIDACAO_FALHOU` com `'editalId'` |
| 11→12 | rascunho no **Edital C** (07/2025) → `enviar` | **201** (rascunho pode) → **409** `FORA_DO_PRAZO` (RN05 cobra a janela no **envio**) |
| 22 | `POST /api/usuarios` `@gmail.com` | **400** `EMAIL_INSTITUCIONAL_INVALIDO` (RN01) |
| 23 | `POST /api/usuarios` e-mail duplicado | **409** `EMAIL_JA_CADASTRADO` |

*Fala:* validação **declarativa** nos DTOs (`@NotNull`, `@NotBlank`, `@Size`…) + `@Valid` nos controllers; regra de negócio (janela, e-mail institucional) segue no Service; o `GlobalExceptionHandler` traduz tudo para D2.

## 4. Tratamento centralizado · 1,5 min (requests 14–17 e `curl`)

| # | Request | Prova |
|---|---------|-------|
| 14 | `GET /api/submissoes/{id}/formulario-pdf` | **200** `application/pdf` (RF10) |
| 15 | upload multipart **sem** `arquivo` | **400** `ARQUIVO_INVALIDO` em D2 (era a limitação do cp3) |
| 16 | upload **> 5 MB** | **400** `ARQUIVO_MUITO_GRANDE` |
| 17 | `GET /api/inexistente` (logado) | **404** `RECURSO_NAO_ENCONTRADO` |

Upload grande por `curl` (ou use o request 16 do Insomnia anexando um PDF > 5 MB):

```bash
# 1) login do aluno guardando o cookie
curl -s -c cj.txt -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' -d '{"email":"aluno@upe.br","senha":"aluno@123"}'

# 2) arquivo de 6 MB e envio (submissão criada no request 13; id 2 em banco limpo)
head -c 6291456 /dev/zero > documento-6mb.pdf
curl -i -b cj.txt -X POST http://localhost:8080/api/submissoes/2/documentos \
  -F tipoDocumento=HISTORICO_ESCOLAR -F 'arquivo=@documento-6mb.pdf;type=application/pdf'
# → 400 {"status":400,"erro":"ARQUIVO_MUITO_GRANDE","mensagem":"O arquivo excede o tamanho máximo de 5 MB"}
```

*Fala:* **um** `@RestControllerAdvice` (`GlobalExceptionHandler`) cobre validação, upload, 415, 401/403 e um fallback **500** (`ERRO_INTERNO`) que loga a stack mas **não** devolve stack trace ao cliente.

## 5. Gerenciador e isolamento entre alunos · 1,5 min (requests 18–26)

| # | Request | Prova |
|---|---------|-------|
| 18 | logout (200) → 19 login gerenciador | **200** — troca de perfil |
| 20 | `GET /api/gerenciador/submissoes` | **200** (a mesma rota do request 06) |
| 21 | `GET …/exportar-csv` | **200** `text/csv` (RF18) |
| 24→25 | cria o *outro aluno* → login | **201** → **200** |
| 26 | `GET /api/submissoes/{id}` de submissão **de outro aluno** | **404** (RN06 — não vaza nem a existência) |

## Plano B — se a rede ou o Docker falhar · 30 s

Não precisa de Docker nem PostgreSQL (H2 em memória, profile `test`):

```bash
./mvnw test
```

Mostrar a saída `Tests run: … Failures: 0, Errors: 0` — a suíte automatizada cobre os mesmos casos: `AuthApiTest` (login/me/logout/cookie), `AutorizacaoApiTest` (401/403), `ErroApiTest` (400/415/405/404/upload), `SeedLoginTest` (credenciais do seed), além de `SubmissaoApiTest` e `DocumentoApiTest` (409, 404 RN06, validação).

## Referência rápida — o que cada status prova

| Status | Critério | Request |
|--------|----------|---------|
| **401** | autenticação | 01, 02, 03 |
| **403** | autorização | 06, 07, 08 |
| **400** | dado inválido | 09, 10, 15, 16, 22 |
| **409** | regra de negócio | 12, 23 |
| **404** | recurso inexistente / RN06 | 17, 26 |

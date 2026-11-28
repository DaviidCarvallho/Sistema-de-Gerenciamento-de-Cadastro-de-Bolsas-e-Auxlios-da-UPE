# Plano de Issues — Checkpoint 4 (Erros e Segurança) e Checkpoint 5 (Integração Final)

**Data:** 2026-11-28 · **Times:** back-end `sgba-backend` · front-end `Mur1love/SGBA-Frontend`
**Fonte dos critérios:** PDF da disciplina (`Avaliação (1).pdf`) + `requisitos.md` do front-end (RF/RNF/RN) + `docs/decisoes-checkpoint3.md` (D1–D9).

> **Numeração no GitHub:** as 13 issues foram criadas no repo `DaviidCarvallho/Sistema-de-Gerenciamento-de-Cadastro-de-Bolsas-e-Auxlios-da-UPE` como **#13 a #25** (os números #7–#12 já estavam consumidos pelos PRs do cp3). As issues do cp3 continuam sendo #1–#6. Os dois milestones criados são **"Checkpoint 4 — Tratamento de Erros e Segurança"** e **"Checkpoint 5 — Integração Final + Arguição"**.

---

## 1. Diagnóstico: o que já está pronto e o que falta

### 1.1 Back-end — situação atual

| Checkpoint 3 (20%) | Situação |
|---|---|
| Entidades JPA vs DER | ✅ 11 entidades auditadas (`docs/auditoria-entidades-der.md`) |
| Repositories | ✅ 11/11 com consultas de negócio |
| Services com RN | ✅ RN01–RN12 implementadas |
| Controllers REST | ✅ verbos/status corretos |
| Evidência | ✅ Insomnia (86 requests) + Postman + `docs/demo-checkpoint3.md` |

**Lacunas reais que derrubam nota no cp4:**

| Lacuna | Evidência | Impacto |
|---|---|---|
| **Nenhuma validação Bean Validation** | `grep jakarta.validation src/main` → 0 ocorrências. Validação é manual em `service/Validacao.java` (chamada dentro do service) | Critério "Validação de dados implementada" cai para *parcial* |
| **Spring Security inexistente** | `pom.xml` sem `spring-boot-starter-security` | Critérios "Autenticação" e "Autorização" ficam em 0 |
| **Autorização é um header do cliente** | `X-Usuario-Id` em 24 pontos — qualquer um pode enviar `X-Usuario-Id: 3` e virar gerenciador | Autorização inexistente de fato (não é *parcial*, é 0) |
| **Handlers de erro faltando** | `GlobalExceptionHandler` não cobre `MethodArgumentNotValidException`, `MissingServletRequestPartException` (limitação já documentada no audit cp3), `MaxUploadSizeExceededException`, `MissingRequestHeaderException`, `HttpMediaTypeNotSupportedException`, `ConstraintViolationException`, 401/403 | Critério "Tratamento centralizado" em *parcial* |
| **Sem CORS** | nenhum `CorsConfigurationSource` | Front-end em `localhost:5173` não fala com `localhost:8080` |
| **Senha é placeholder** | `DevSeedData` grava `senhaHash = "cp3-sem-auth-substituido-no-cp4"` | Não há credencial real para demonstrar |

### 1.2 Front-end — situação atual

| Item | Situação |
|---|---|
| Stack | Vite 7 + React 19 + TS + Tailwind 4 + react-router 7 + lucide-react ✅ |
| Telas | 12 telas / 2.577 linhas (`pages/`, `components/`, `context/`) ✅ (protótipo navegável) |
| **Integração com a API** | ❌ **zero** `fetch`/`axios` — tudo vem de `data/mock.ts` |
| **Login** | ❌ `AuthContext` faz `login(role)` — escolhe o papel e inventa o usuário (`Ana Souza` / `Carlos Lima`) |
|orf Roles | ❌ só `aluno` e `gerenciador` (falta `professor`) |

### 1.3 Extras do DRS que ficaram de fora no cp3 (entram nesta leva)

| Requisito | Onde está | Status |
|---|---|---|
| **RF10 — Geração de PDF do formulário** + **RNF05** (OpenPDF/iText/Flying Saucer) | §3.3 e §4 do `requisitos.md`; listado como *diferencial* | ❌ não implementado |
| **RF18 — Exportação CSV de submissões** | §3.5 e §6 do `requisitos.md`; o front já tem a tela `gerenciador/Relatorios.tsx` | ❌ não implementado |
| RF13 — resolução de pendência pelo aluno | coberto por RN03 + `PENDENTE_DOCUMENTOS` | ✅ parcial |
| RF15 — tela de avaliação detalhada | `gerenciador/Avaliar.tsx` (mock) + `GET /api/submissoes/{id}` | ✅ back-end pronto, front mock |
| RF17 — notificação ao aluno | `NotificacaoController` (RF17 inbox) | ✅ back-end pronto, front mock |

### 1.4 Feedback do professor no checkpoint 3 (2026-11-28) — **#26**

> *"Remover criar aluno pois é redundante com criar usuário. Verificar possíveis endpoints de redundância de criação de usuário e tipos de usuário."*
> *"Pensar em pra onde mandar os arquivos."*

| Ponto | Diagnóstico no código | Resposta |
|---|---|---|
| Criação de aluno | `POST /api/usuarios` (com `funcao=ALUNO`) **+** `POST /api/alunos` (com `usuarioId`) = **2 chamadas**, e no meio fica um usuário `ALUNO` **sem perfil** (inconsistente — `alunos` é 1:1 com `usuarios` via `@MapsId`) | **#26**: um único `POST /api/alunos` cria usuário + perfil em uma transação; `POST /api/usuarios` deixa de aceitar `funcao=ALUNO` |
| Demais criações | `programas`, `editais`, `perguntas`, `exigencias` são sub-recursos com FK; `PUT` de aluno vs usuário atualizam dados distintos — **sem redundância** | Documentado na auditoria dentro da #26 |
| Arquivos | `ArmazenamentoService` grava em disco local (`./storage`) — **efêmero no Render**; os PDFs sumiriam a cada redeploy | **#26 (decisão)** + **#27 (implementação)**: Supabase Storage via REST (RNF06 já previa "disco **ou bucket**"), disco fica para o `dev` |

### 1.5 Meta do grupo: projeto rodando na internet

**Tudo no Render** (decisão do time, 2026-11-28 — uma conta, um dashboard): Static Site para o front (grátis, nunca dorme) + Web Service via Dockerfile para o back (o Render **não tem runtime Java nativo**) + Supabase (Postgres + Storage). Fatada em **#27 → #28 → #29**, num milestone próprio fora da rubrica.

---

## 2. Estratégia de autenticação (decisão do time)

**Sessão com cookie (Spring Security padrão).**

- `POST /api/auth/login` (JSON `{email, senha}`) → cria a sessão, devolve `Set-Cookie: SESSION=...; HttpOnly; SameSite=Lax`.
- `POST /api/auth/logout` → invalida a sessão.
- `GET /api/auth/me` → dados do usuário autenticado (usado pelo front para decidir a rota pós-login).
- **CSRF: desligado nesta versão (simplificação deliberada).** Front e back ficam *same-origin* no **dev** (proxy do Vite) **e no deploy** (Rewrite Rule do static site no Render, `/api/*` → back — Issue #29), e o cookie sai com `SameSite=Lax` — o que já impede o envio do cookie num POST vindo de outro site. Configurar CSRF (`CookieCsrfTokenRepository` + header no front) acrescentaria um bug clássico de integração sem acrescentar critério de nota. Documentar a decisão no `SecurityConfig` e saber responder na arguição: *"em produção, com o front em outro domínio de verdade, ligaríamos CSRF"*.
- **CORS: não configurar (simplificação deliberada).** Mesma razão: com o proxy (dev) e o rewrite (deploy), o browser nunca vê uma origem diferente — o CORS não é exercitado. Se um dia o front for servido de outro domínio de verdade, são 10 linhas de `CorsConfigurationSource` com origem explícita.
- **Dev**: o front usa **proxy do Vite** (`/api` → `http://localhost:8080`), o que torna tudo *same-origin*. Não há `.env` nem variável de API no front — a base é `/api`, fixa.

---

## 3. Fatiamento — 17 issues, 4 pessoas, 5 ondas

> Regra do time: **1 issue = 1 branch `feature/issue-N-<tema>` = 1 PR (< ~600 linhas)** (D9 do cp3, mantida).
> Nenhuma issue bloqueia outra dentro da mesma onda. As dependências estão marcadas como **bloqueio real** (precisa do merge) ou **contrato** (dá para codar em paralelo seguindo a assinatura definida na issue).

### Onda 0 — feedback do professor (o Mur1love resolve SOZINHO, antes de distribuir o resto)

| Issue | Título | Dono | Bloqueio real |
|---|---|---|---|
| **#26** | Endpoint único de criação de aluno (sem redundância) + decisão de armazenamento | **P1** Mur1love | — (é a primeira) |

> **Por que primeiro:** a #26 mexe nos mesmos arquivos que #13 (DTOs + controllers), #14 (`UsuarioService`) e #16 (controllers). Resolver antes evita que a equipe refatore em cima de um contrato que está mudando. A **parte B** (decisão de armazenamento) já está escrita no corpo da issue — a #27 pode começar assim que o Mur1love aprovar a decisão, sem esperar o merge.

### Onda 1 — fundações (paralelo, sem bloqueio interno)

| Issue | Título | Dono | Bloqueio real |
|---|---|---|---|
| **#14** | Autenticação por sessão + Spring Security (RBAC) | **P1** Mur1love | #26 (merge) |
| **#13** | Bean Validation nos DTOs (`@Valid` nos controllers) | **P2** julianaandrade123 | #26 (merge) |
| **#19** | PDF do formulário de inscrição (RF10/RNF05) | **P3** DaviidCarvallho | — |
| **#21** | Front: cliente HTTP + sessão + login real | **P4** jaircalado | — (contrato do login definido na issue) |

### Onda 2 — integração da segurança + extras (paralelo)

| Issue | Título | Dono | Bloqueio real |
|---|---|---|---|
| **#16** | Trocar `X-Usuario-Id` por usuário autenticado + `@PreAuthorize` | **P1** Mur1love | #14 (merge) · #26 (mesmos controllers) |
| **#15** | Tratamento de erros centralizado completo + CORS | **P2** julianaandrade123 | — |
| **#20** | Exportação CSV de submissões (RF18) | **P3** DaviidCarvallho | — |
| **#22** | Front: telas do aluno na API real | **P4** jaircalado | #21 (merge) |

### Onda 3 — provas e telas restantes (paralelo)

| Issue | Título | Dono | Bloqueio real |
|---|---|---|---|
| **#17** | Seed com credenciais reais + suíte de testes (400/401/403/404) | **P2** julianaandrade123 | #13, #14, #15, #16 (merge) |
| **#18** | Evidência do cp4: coleção Insomnia de segurança + roteiro de demo | **P4** jaircalado | #13, #14, #15, #16 (merge) |
| **#23** | Front: telas do gerenciador na API real | **P3** DaviidCarvallho | #21 (merge) |
| **#25** | Documentação da arquitetura + roteiro de arguição + ajustes ao vivo | **P1** Mur1love | #14, #16 (merge) |

### Onda 4 — fechamento

| Issue | Título | Dono | Bloqueio real |
|---|---|---|---|
| **#24** | Fluxos ponta a ponta + evidências visuais do cp5 | **P4** + apoio P1/P3 | #22, #23 (merge) |

### Mapa de dependências

```
#26 ──► #13 ──┐
      #14 ──► #16 ──┬──► #17
             └──►   ├──► #18
      #15 ──────────┘
      #21 ──► #22 ──┬──► #24
             └──► #23 ─┘
      #19, #20  (independentes)
      #25 (depende de #14 + #16 para descrever a arquitetura final)
```

### Linha do deploy (milestone próprio, fora da rubrica)

```
#26 (Parte B: decisão) ──► #27 (Supabase Storage) ──► #28 (Render + Supabase Postgres) ──► #29 (Render Static Site + rewrites)
```

- A **#27** pode começar **antes** do merge da #26 — a decisão já está escrita no corpo dela.
- A **#28** também precisa de #14/#16/#17 mergeadas (o app no ar tem que ser o seguro).
- **Onde entra na agenda:** a #27 entra na onda 2 ou 3 (quando Daviid fechar #19/#20); #28 e #29 entram depois da onda 3.

### Conflitos de merge previstos e como evitá-los

| Arquivo | Issues que tocam | Regra |
|---|---|---|
| `controller/**` | #13 (anota `@Valid`), #16 (troca o header) | **Dono único por arquivo**: #13 e #16 mexem nos mesmos métodos. Regra: quem fizer #16 roda `git merge main` antes de abrir o PR e resolve mantendo as duas alterações. |
| `config/GlobalExceptionHandler.java` | #15 (dona) | #13 **não** cria handler: só adiciona as anotações. O handler de `MethodArgumentNotValidException` entra em #15. |
| `config/DevSeedData.java` | #17 (dona) | #14 só toca `Usuario.senhaHash`/`UsuarioService`, não o seed. |
| `dto/**` | #13 (dona), #14 (novos DTOs de auth) | #14 cria `dto/AuthRequest.java` / `dto/AuthResponse.java` (arquivos novos, sem sobreposição). |
| `service/UsuarioService.java` | #14 (dona) | #13 não toca service — a validação é declarativa no DTO. |
| `config/SecurityConfig.java` | #14 (dona) | Ninguém mais toca — o CORS não é configurado nesta versão (decisão §2). |
| Front `src/api/**` | #21 (dona) | #22 e #23 só consomem `src/api/**`; se o cliente ainda não estiver mergeado, criam um stub local com a mesma assinatura. |

---

## 4. Cobertura dos critérios de avaliação

### Checkpoint 4 (20%) — 5 critérios

| Critério | Issue | Como fica demonstrado |
|---|---|---|
| Validação de dados | **#13** | `@NotNull/@NotBlank/@Size/@Email` nos DTOs + `@Valid` nos controllers + validação de campo cruzado da RN11 (`tipoDocumento=OUTRO` ⇒ `descricaoPersonalizada` obrigatória) |
| Tratamento centralizado + status corretos | **#15** | `@RestControllerAdvice` cobrindo 400 (payload inválido, multipart, upload grande, tipo não suportado), 401, 403, 404, 409 — todos no corpo `{status, erro, mensagem}` |
| Autenticação | **#14** | `POST /api/auth/login` com BCrypt + sessão + `GET /api/auth/me` |
| Autorização | **#14** + **#16** | `@PreAuthorize` por `ROLE_ALUNO/ROLE_PROFESSOR/ROLE_GERENCIADOR` (RNF03) nas rotas e nos métodos; `X-Usuario-Id` eliminado — o usuário vem do `SecurityContext` |
| Evidência (dado inválido / acesso sem permissão) | **#17** + **#18** | Suíte de testes automatizada + coleção Insomnia com os casos de erro e roteiro de demo |

### Checkpoint 5 (30%) — 4 critérios

| Critério | Issue | Como fica demonstrado |
|---|---|---|
| Front-end integrado ao back-end real | **#21**, **#22**, **#23** | `data/mock.ts` sai de cena; `src/api/**` fala com a API via `/api` (proxy do Vite no dev, rewrite do Render no deploy); sessão por cookie |
| Principais fluxos do Figma ponta a ponta | **#24** | Aluno: login → catálogo → candidatura (wizard) → envio → upload → acompanhamento. Gerenciador: login → painel → avaliação → mudança de status → notificação chega ao aluno |
| Explicação da arquitetura | **#25** | `docs/arquitetura.md` (camada a camada, onde está cada RN) + roteiro de arguição |
| Pequeno ajuste ao vivo no código | **#25** | 2 ajustes pré-preparados (validar campo novo, reabrir transição de status) com runbook de execução em ≤ 2 min |

### Bônus do DRS (fora da nota dos checkpoints, mas no escopo pedido)

| Requisito | Issue |
|---|---|
| RF10 + RNF05 (PDF do formulário) | **#19** |
| RF18 (exportação CSV) | **#20** |

---

## 4.1 Feedback do professor e meta do grupo (novas issues)

| Issue | Responde a | Dono | Milestone |
|---|---|---|---|
| **#26** | *"Remover criar aluno — é redundante com criar usuário"* + *"verificar redundâncias de criação/tipos de usuário"* + *"pensar em pra onde mandar os arquivos"* (decisão) | Mur1love | cp4 — **primeira a fechar** |
| **#27** | *"Pensar em pra onde mandar os arquivos"* (implementação: Supabase Storage) | DaviidCarvallho | Deploy |
| **#28** | Grupo: projeto rodando na internet (back-end) | Mur1love | Deploy |
| **#29** | Grupo: projeto rodando na internet (front-end como Static Site no Render) | jaircalado | Deploy |

**A decisão de armazenamento** (respondida na #26, implementada na #27):

| Opção | Veredito |
|---|---|
| Disco local (`sgba.storage.dir`, D7) | ✅ fica para o `dev` (demo offline do Insomnia) · ❌ **efêmero no Render** — os PDFs sumiriam a cada redeploy |
| **Supabase Storage (REST, sem SDK)** | ✅ **escolhido** — mesmo provedor do Postgres, free tier, bucket privado acessado só pelo back-end com a `service_role` |
| S3 / R2 / MinIO | ❌ outra conta/projeto sem ganho aqui |

**A arquitetura do deploy** (o motivo das escolhas da #28/#29):

| Peça | Onde | Por quê |
|---|---|---|
| Front | **Render Static Site** | build estático do Vite, grátis no plano Hobby e **nunca dorme**; é a plataforma que já hospeda o back (uma conta só) |
| Back | **Render** (free, **Dockerfile** — Render não tem runtime Java nativo) | free tier; aviso de cold start (~15 min dormindo, 30–60 s para acordar) |
| Banco | **Supabase Postgres** via **Session Pooler (porta 5432)** | a conexão direta é **IPv6-only** e o Render **não faz outbound IPv6** → a string "direta" falha no primeiro deploy; a porta 6543 (transaction pooler) **não** suporta prepared statements do Hibernate |
| Arquivos | **Supabase Storage** | #27 |
| Colagem front↔back | **Rewrite Rule do static site** (`/api/*` → a URL pública do back) | mantém o browser em **uma origem** → o cookie `SameSite=Lax` funciona, **não** precisa de CORS nem de CSRF, e o `src/api/**` da #21 não muda nada. A regra do SPA (`/* → /index.html`) fica **depois** dela; config versionada em `frontend/render.yaml` |

---

## 5. Riscos e mitigações

| Risco | Mitigação |
|---|---|
| CSRF quebrando o front | **Desligado nesta versão** (decisão em §2): cookie `SameSite=Lax` + same-origin (proxy do Vite no dev, rewrite do Render no deploy) cobrem a demo e o deploy; a decisão fica documentada no `SecurityConfig` e no roteiro de arguição |
| CORS com origem errada | **Não configurado nesta versão** — o browser sempre fala com a origem do front (proxy do Vite no dev, rewrite do Render no deploy) |
| Troca do header quebrando os services | D1 já previa: as assinaturas dos services **não mudam** — só a origem do `usuarioId` (controller) |
| Escopo do front maior que o tempo | #22 e #23 são fatiados por perfil (aluno / gerenciador); se apertar, #23 entrega primeiro os 2 fluxos do critério (painel + avaliar) e o `Editais` fica só de leitura |
| "Ajuste ao vivo" travar na arguição | #25 entrega os 2 ajustes **já implementados e commitados** como branches de um arquivo cada — na hora basta abrir a branch e mostrar o diff |
| Semana corrida no fim do semestre | A ordem das ondas põe os **critérios de nota** (#13, #14, #15, #16, #17, #18, #21–#24) antes dos extras (#19, #20) — se o tempo acabar, os extras são os primeiros a sair |
| Deploy no Render **dormir** no meio da demo (cold start de 30–60 s) | keep-alive ping a cada 10 min (#28) + abrir o link 10 min antes de apresentar + aviso no README |
| Conexão com o Supabase falhar **no primeiro deploy** | usar a string do **Session Pooler (5432)** — a direta é IPv6-only e o Render não faz outbound IPv6 (#28) |
| O front deployado recusar o upload (413) | rewrites estáticos do Render **não têm** o limite de 4,5 MB do Vercel — mesmo assim a #29 manda testar um arquivo de ~4,9 MB e traz o plano A (limitar a 4 MB) |

## 5.1 Simplificações deliberadas (o que este plano **não** pede)

O critério de avaliação é o PDF da disciplina — não produção. Tudo o que ficou de fora aqui ficou de fora **de propósito**; sabendo responder "por quê" na arguição vale mais do que ter implementado:

| Corte | Por que cortou | O que responder se perguntarem |
|---|---|---|
| **CSRF desligado** | Front e back *same-origin* (proxy do Vite no dev, rewrite do Render no deploy) + cookie `SameSite=Lax` já cobrem a demo e o deploy; ligar CSRF demandaria ler cookie e mandar header em cada mutação | "Em produção, com o front em outro domínio de verdade, ligaríamos `CookieCsrfTokenRepository`" |
| **CORS não configurado** | Não é exercitado nem em dev nem no deploy — o browser sempre fala com a origem do front | "O proxy/rewrite resolve same-origin; para front em domínio próprio são 10 linhas" |
| **Sem `.env` / variável de API no front** | `BASE = "/api"` fixo + proxy; uma peça de config a menos para dar errado na demo | — |
| **Sem validador de classe customizado** (RN11) | A regra cruzada já é validada no service (`400`); um `ConstraintValidator` são ~40 linhas para replicar o que funciona | "Bean Validation cobre campos; a regra cruzada fica na camada de negócio" |
| **Sem `@PreAuthorize` no service** | O papel é barrado no controller; o dono (RN06) já é checado no service — a mesma regra em dois lugares é dois lugares para divergir | RNF03 pede "rotas e métodos"; a barreira no controller + RN06 no service cobre as duas dimensões |
| **Sem handlers para 404/405/400 genéricos** | O Spring já devolve o status certo; o que pontua é o body dos casos de validação/segurança | — |
| **`Editais.tsx` do gerenciador só de leitura** | O seed já cria editais prontos; o cadastro (perguntas/exigências) **não entra** em nenhum fluxo de demo do cp5 | "O fluxo do DRS que o avaliador vê é o do aluno e o de avaliação; o cadastro completo ficaria numa iteração seguinte" |
| **Sem Flyway** | `ddl-auto=update` foi aceito no cp3 (D5) e não pontua em cp4/cp5 | "Migrations ficariam para a próxima iteração" |
| **2 ajustes ao vivo (não 3)** | O critério pede "um pequeno ajuste"; um principal + um de reserva | — |
| **Sem testes de e2e com Playwright** | Adicionar framework de teste ao front agora é infra para 1 demonstração; `curl` + gravação de tela cobrem | — |

---

## 6. Definição de pronto (DoD) — vale para todas as issues

- [ ] `./mvnw test` verde (profile `test`, H2) — nenhuma regressão
- [ ] 1 branch `feature/issue-N-<tema>` + 1 PR com link para a issue
- [ ] Corpo do PR: o que mudou, como testar, evidência (print/log/curl)
- [ ] Nenhum arquivo fora do escopo declarado na issue foi tocado (evita conflito de merge)
- [ ] Decisão técnica nova documentada **no lugar onde vive** (comentário no código ou seção do `arquitetura.md`) — sem doc separado de decisões

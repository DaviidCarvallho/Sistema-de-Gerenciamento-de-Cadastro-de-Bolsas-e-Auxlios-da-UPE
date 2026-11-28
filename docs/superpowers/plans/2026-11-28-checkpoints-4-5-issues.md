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

---

## 2. Estratégia de autenticação (decisão do time)

**Sessão com cookie (Spring Security padrão).**

- `POST /api/auth/login` (JSON `{email, senha}`) → cria a sessão, devolve `Set-Cookie: SESSION=...; HttpOnly`.
- `POST /api/auth/logout` → invalida a sessão.
- `GET /api/auth/me` → dados do usuário autenticado (usado pelo front para decidir a rota pós-login).
- **CSRF**: sessão por cookie exige proteção CSRF → usar `CookieCsrfTokenRepository.withHttpOnlyFalse()` (cookie `XSRF-TOKEN` lido pelo front e devolvido no header `X-XSRF-TOKEN`). **Não desabilitar CSRF** — desabilitá-lo é o tipo de detalhe que o avaliador de segurança pergunta na arguição.
- **CORS**: `CorsConfigurationSource` com `allowedOrigins = http://localhost:5173`, `allowCredentials = true`, `exposedHeaders = Location`. Não pode ser `*` com credenciais.
- **Dev**: o front usa **proxy do Vite** (`/api` → `http://localhost:8080`), o que torna tudo *same-origin* e evita CORS/CSRF no ambiente de demonstração. O CORS do back-end é a garantia para build separado.

---

## 3. Fatiamento — 13 issues, 4 pessoas, 4 ondas

> Regra do time: **1 issue = 1 branch `feature/issue-N-<tema>` = 1 PR (< ~600 linhas)** (D9 do cp3, mantida).
> Nenhuma issue bloqueia outra dentro da mesma onda. As dependências estão marcadas como **bloqueio real** (precisa do merge) ou **contrato** (dá para codar em paralelo seguindo a assinatura definida na issue).

### Onda 1 — fundações (paralelo, sem bloqueio interno)

| Issue | Título | Dono | Bloqueio real |
|---|---|---|---|
| **#14** | Autenticação por sessão + Spring Security (RBAC) | **P1** Mur1love | — |
| **#13** | Bean Validation nos DTOs (`@Valid` nos controllers) | **P2** julianaandrade123 | — |
| **#19** | PDF do formulário de inscrição (RF10/RNF05) | **P3** DaviidCarvallho | — |
| **#21** | Front: cliente HTTP + sessão + login real | **P4** jaircalado | — (contrato do login definido na issue) |

### Onda 2 — integração da segurança + extras (paralelo)

| Issue | Título | Dono | Bloqueio real |
|---|---|---|---|
| **#16** | Trocar `X-Usuario-Id` por usuário autenticado + `@PreAuthorize` | **P1** Mur1love | #14 (merge) |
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
#14 ──► #16 ──┬──► #17
             ├──► #18
#13 ──────────┘
#15 ─────────► #17, #18
#21 ──► #22 ──┬──► #24
       └──► #23 ─┘
#19, #20  (independentes)
#25 (depende de #14 + #16 para descrever a arquitetura final)
```

### Conflitos de merge previstos e como evitá-los

| Arquivo | Issues que tocam | Regra |
|---|---|---|
| `controller/**` | #13 (anota `@Valid`), #16 (troca o header) | **Dono único por arquivo**: #13 e #16 mexem nos mesmos métodos. Regra: quem fizer #16 roda `git merge main` antes de abrir o PR e resolve mantendo as duas alterações. |
| `config/GlobalExceptionHandler.java` | #15 (dona) | #13 **não** cria handler: só adiciona as anotações. O handler de `MethodArgumentNotValidException` entra em #15. |
| `config/DevSeedData.java` | #17 (dona) | #14 só toca `Usuario.senhaHash`/`UsuarioService`, não o seed. |
| `dto/**` | #13 (dona), #14 (novos DTOs de auth) | #14 cria `dto/AuthRequest.java` / `dto/AuthResponse.java` (arquivos novos, sem sobreposição). |
| `service/UsuarioService.java` | #14 (dona) | #13 não toca service — a validação é declarativa no DTO. |
| `config/SecurityConfig.java` | #14 (dona) | #15 não toca: o CORS vai em `config/CorsConfig.java` (arquivo novo). |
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
| Front-end integrado ao back-end real | **#21**, **#22**, **#23** | `data/mock.ts` sai de cena; `src/api/**` fala com `localhost:8080` via proxy do Vite; sessão e CSRF tratados |
| Principais fluxos do Figma ponta a ponta | **#24** | Aluno: login → catálogo → candidatura (wizard) → envio → upload → acompanhamento. Gerenciador: login → painel → avaliação → mudança de status → notificação chega ao aluno |
| Explicação da arquitetura | **#25** | `docs/arquitetura.md` (camada a camada, onde está cada RN) + roteiro de arguição de 8 min |
| Pequeno ajuste ao vivo no código | **#25** | 3 ajustes pré-preparados (validar campo novo, adicionar transição de status, incluir coluna no CSV) com runbook de execução em ≤ 2 min |

### Bônus do DRS (fora da nota dos checkpoints, mas no escopo pedido)

| Requisito | Issue |
|---|---|
| RF10 + RNF05 (PDF do formulário) | **#19** |
| RF18 (exportação CSV) | **#20** |

---

## 5. Riscos e mitigações

| Risco | Mitigação |
|---|---|
| CSRF quebrando o front (sessão por cookie) | #14 define `CookieCsrfTokenRepository.withHttpOnlyFalse()` e publica o contrato; #21 implementa o envio do header `X-XSRF-TOKEN` |
| CORS com `allowCredentials` e origem `*` (erro clássico) | #15 exige `allowedOrigins` explícito; o front usa proxy do Vite em dev |
| `devise`/troca do header quebrando os services | D1 já previa: as assinaturas dos services **não mudam** — só a origem do `usuarioId` (controller) |
| Escopo do front maior que o tempo | #22 e #23 são fatiados por perfil (aluno / gerenciador); se apertar, #23 entrega primeiro os 2 fluxos do critério (painel + avaliar) |
| "Ajuste ao vivo" travar na arguição | #25 entrega os 3 ajustes **já implementados e commitados** como branches/PRs de um arquivo cada — na hora basta abrir o PR e dizer o que mudou |
| Semana corrida no fim do semestre | A ordem das ondas põe os **critérios de nota** (#13, #14, #15, #16, #17, #18, #21–#24) antes dos extras (#19, #20) — se o tempo acabar, os extras são os primeiros a sair |

---

## 6. Definição de pronto (DoD) — vale para todas as issues

- [ ] `./mvnw test` verde (profile `test`, H2) — nenhuma regressão
- [ ] 1 branch `feature/issue-N-<tema>` + 1 PR com link para a issue
- [ ] Corpo do PR: o que mudou, como testar, evidência (print/log/curl)
- [ ] Nenhum arquivo fora do escopo declarado na issue foi tocado (evita conflito de merge)
- [ ] `docs/decisoes-checkpoint4.md` atualizado se a issue introduce uma decisão técnica nova (D10+)

# Arquitetura do SGBA

> Documento de apoio à arguição (Checkpoint 5, Issue #25). As decisões técnicas ficam em
> [`docs/decisoes-checkpoint3.md`](decisoes-checkpoint3.md) (D1–D9) e nos comentários do código —
> este documento descreve **como o sistema está organizado hoje** e **onde vive cada regra**.

---

## 1. Visão geral

O **SGBA (Sistema de Gerenciamento de Bolsas e Auxílios)** é uma API Spring Boot 4 + um front-end
React (Vite + TypeScript) que automatiza a candidatura de alunos da UPE a programas de bolsas.

**Atores:** `ALUNO` (candidata-se), `PROFESSOR` (orientador — sem telas no protótipo), `GERENCIADOR`
(gere editais, avalia submissões e gera relatórios).

**Fluxo de uma candidatura, em 5 linhas:**

1. A PROPG cadastra **programas** e **editais** (com perguntas e exigências de documentos);
2. O **aluno** preenche o wizard de candidatura (dados → projeto → documentos) e **salva rascunhos**;
3. Ao **enviar**, o back valida janela (RN05) e completude (RN12), gera o **protocolo** `#AAAA-XXXX`
   (RN02), faz o **snapshot** do mérito (RN09) e registra o **histórico** (RN07);
4. O **gerenciador** avalia: valida documentos, muda status (`EM_ANALISE` → `APROVADA`/`INDEFERIDA`/
   `PENDENTE_DOCUMENTOS`) — cada mudança notifica o aluno (RF17);
5. Aluno acompanha a **timeline** (RF12), resolve pendências (RF13) e exporta **CSV/PDF**
   (RF18/RF10) no lado do gerenciador.

**Front-end** (`Mur1love/SGBA-Frontend`): 12 telas (protótipo do cp1) integradas à API real (cp5).
Camadas do front: `pages/**` (telas) → `api/endpoints.ts` (única porta de entrada da API — telas
**não** chamam `fetch`) → `api/client.ts` (`fetch` único com `credentials: "include"`, `ApiError`
com o corpo D2 do back, 401 → `/login`) → `context/AuthContext.tsx` (sessão real via
`/api/auth/login` + bootstrap `/api/auth/me`). Em dev o proxy do Vite (`/api` → `:8080`) mantém
front e back *same-origin*; no deploy a Rewrite Rule do Render faz o mesmo papel.

---

## 2. Camadas do back-end

Pacote raiz: `br.edu.upe.sgba`. A tabela de responsabilidades (do README) atualizada:

| Camada | Responsabilidade | Regra forte |
|---|---|---|
| `controller/` | Só HTTP: verbo, status, `Location`, multipart, `Pageable` | **zero `if` de negócio** (RNF02) — validação por `@Valid`/`@PreAuthorize` declarativa |
| `service/` | Regras de negócio (RN), transações (`@Transactional`), orquestração | toda RN tem **um** lugar; helpers `Validacao`/`exigeFuncao` |
| `repository/` | Spring Data JPA + consultas de negócio (`@Query`, derivadas) | 11 repositórios (Issue 1) |
| `dto/` | `record`s de entrada/saída com Bean Validation (`@Valid`) | **nunca** entidades atravessam a borda |
| `entity/` | JPA — mapeamento do DER v3 | entidades só dentro do service |
| `exception/` | `RegraNegocioException` (D2), `RecursoNaoEncontradoException`, handlers | todo erro sai no corpo `{status, erro, mensagem}` |
| `config/` | `SecurityConfig` (sessão/RBAC), `GlobalExceptionHandler`, `DevSeedData` | perfil `dev` seed; erros centralizados |
| `pdf/` | Geração do formulário de inscrição (RF10/RNF05) | **reaproveita** o service (RN06 não é reimplementada) |
| `csv/` | Exportação de submissões (RF18) | mesmo repositório/filtros do painel (D4) |
| `service/port/` | Portas desacopladas (ex.: `NotificacaoPort` para o hook RF17) | injeção de dependência sem ciclo |

**Módulo front-end:** `frontend/src/api/**` é o contrato único (Issue #21); telas consomem apenas
`endpoints.ts`. Estados de carregamento/erro/vazio reusados de `api/useApiState.tsx`.

---

## 3. Fluxo de um request ponta a ponta — `POST /api/submissoes/{id}/enviar`

Caminho real de classes e métodos (o mesmo que o avaliador verá no debugger):

```
HTTP POST /api/submissoes/1/enviar   (cookie SESSION — SameSite=Lax, HttpOnly)
  └─ SecurityFilterChain (SecurityConfig) — sessão válida? senão 401 D2 (RestAuthenticationEntryPoint)
  └─ DispatcherServlet → SubmissaoController.enviar          (@PreAuthorize("hasRole('ALUNO')"))
      @AuthenticationPrincipal SgbaUserPrincipal principal   (Issue #16 — fim do X-Usuario-Id)
      └─ SubmissaoService.enviar(principal.getId(), id)      @Transactional
          ├─ buscar(id) + dono (RN06/§9.2 — não dono → 404 sem vazar)
          ├─ status != RASCUNHO → 409 TRANSICAO_INVALIDA     (máquina RF16)
          ├─ RN05 janela: agora fora de [dataInicio, dataFim] → 409 FORA_DO_PRAZO
          ├─ RN12 coletarPendenciasDeEnvio(s):
          │     termoAceite? perguntas obrigatórias respondidas? exigências com anexo?
          │     → 409 ENVIO_INCOMPLETO ("Envio com N pendência(s): ... • ...")
          ├─ RN09 snapshot: cursoMomento/periodoMomento/craMomento/unidadeMomento ← Aluno
          ├─ RN02 gerarProtocolo(): "#<ano>-%04d" (contador do ano + exists-check, máx. 5 tentativas)
          ├─ s.setStatus(RECEBIDA); dataEnvio = agora; save()
          ├─ RN07 registrarHistorico(RASCUNHO → RECEBIDA, "Envio realizado pelo aluno")  — mesma transação
          ├─ RF17 notificacoes.notificarTransicao(alunoId, submissaoId, "Submissão #2026-0001: RASCUNHO → RECEBIDA")
          └─ 200 OK ← SubmissaoEnviadaResponse {id, protocolo, status, dataEnvio}
```

O front repete **apenas** a mensagem do back na tela (formato D2) — sem inventar texto; os erros
dessa rota são exatamente os demonstrados no fluxo do aluno (`FORA_DO_PRAZO`, `ENVIO_INCOMPLETO`,
`SUBMISSAO_DUPLICADA` na criação, `TRANSICAO_INVALIDA`).

---

## 4. Mapa das regras de negócio (RN → arquivo:método → como verificar)

| RN | Onde vive | Como verificar ao vivo |
|---|---|---|
| **RN01** — e-mail institucional `@upe.br` | `service/UsuarioService.criarUsuario` (+ `atualizar`) — `EMAIL_INSTITUCIONAL_INVALIDO` | `POST /api/usuarios` com e-mail `x@gmail.com` → **400** |
| **RN02** — protocolo `#AAAA-XXXX` anual | `service/SubmissaoService.gerarProtocolo` (D6) | enviar uma candidatura → retorno traz `#2026-0001` |
| **RN03** — editável só em RASCUNHO (ou PENDENTE_DOCUMENTOS p/ anexos) | `service/SubmissaoService.atualizar`; `service/DocumentoAnexoService.anexar/excluir` — `STATUS_NAO_EDITAVEL` | `PUT /api/submissoes/{id}` de uma enviada → **409** |
| **RN04** — motivo obrigatório em `PENDENTE_DOCUMENTOS`/`INDEFERIDA` | `service/SubmissaoService.mudarStatus` — `MOTIVO_OBRIGATORIO` | `PATCH /{id}/status` com `INDEFERIDA` sem motivo → **400** |
| **RN05** — janela de submissões do edital | `service/SubmissaoService.enviar` (RN05) — `FORA_DO_PRAZO` | enviar contra o edital C (07/2025, encerrado) → **409** |
| **RN06** — dono OU gerenciador; não dono → 404 sem vazar | `service/SubmissaoService.detalhe` + `assegurarVisibilidade`; `DocumentoAnexoService` (download/validação); `pdf/FormularioPdfService` reaproveita (não reimplementa) | `GET /api/submissoes/{id}` com outro aluno → **404** |
| **RN07** — histórico append-only na mesma transação | `service/SubmissaoService.registrarHistorico`; `repository/HistoricoStatusRepository` | `GET /{id}/historico` mostra "RASCUNHO → RECEBIDA · Envio realizado pelo aluno" |
| **RN08** — 1 candidatura por aluno/edital | `repository/SubmissaoRepository.existsByEditalIdAndAlunoId` + `SubmissaoService.criar` — `SUBMISSAO_DUPLICADA` | `POST /api/submissoes` 2× no mesmo edital → **409** |
| **RN09** — snapshot do mérito no envio (`*_Momento`) | `service/SubmissaoService.enviar` (RN09) | mudar o CRA do aluno **depois** do envio → PDF/detalhe/CSV mostram o CRA do momento |
| **RN10** — orientador deve ser `PROFESSOR` | `service/SubmissaoService.validarOrientador` — `ORIENTADOR_INVALIDO`; lista real em `UsuarioService.listarPorFuncao` | `POST /api/submissoes` com `orientadorId` de aluno → **400** |
| **RN11** — `OUTRO` exige `descricaoPersonalizada`; regras de arquivo | `service/DocumentoAnexoService.anexar` — `DESCRICAO_OBRIGATORIA`; tamanho/validação de arquivo (`ARQUIVO_INVALIDO`, `ARQUIVO_MUITO_GRANDE`) | multipart com `tipoDocumento=OUTRO` sem descrição → **400** |
| **RN12** — completude do envio | `service/SubmissaoService.coletarPendenciasDeEnvio` — `ENVIO_INCOMPLETO` (diz o que falta) | enviar sem termo/pergunta/anexos → **409** listando cada pendência |

Consultas de unicidade no banco (a segunda barreira das RNs): `uk_email_usuario` (RN01),
`uk_edital_numero_ano`, `uk_exigencia_edital_tipo`, `uk_pergunta_ordem`, `uk_resposta_unica`,
`uk_aluno_edital` (RN08), `uk_cpf_aluno`, `uk_matricula_aluno`, protocolo único (RN02).

---

## 5. Segurança

- **Autenticação: sessão com cookie** (Spring Security, Issue #14). `POST /api/auth/login` (BCrypt)
  cria a sessão; `Set-Cookie: SESSION=...; HttpOnly; SameSite=Lax` — o JS do front **não lê** o
  cookie, o navegador envia sozinho (`credentials: "include"`); `GET /api/auth/me` é o bootstrap do
  front (F5 mantém a sessão); `POST /api/auth/logout` invalida.
- **`X-Usuario-Id` foi removido** (Issue #16): o usuário vem do `SecurityContext`
  (`SgbaUserPrincipal`), injetado via `@AuthenticationPrincipal`. Enviar um header não autentica
  ninguém — a identidade **só** pode vir da sessão.
- **Autorização: RBAC com `@PreAuthorize`** (`@EnableMethodSecurity`), três papéis
  (`ROLE_ALUNO`/`ROLE_PROFESSOR`/`ROLE_GERENCIADOR` — RNF03). **Sem sessão → 401** D2
  (`RestAuthenticationEntryPoint`); **papel errado → 403** D2 (`RestAccessDeniedHandler`).

**Matriz de rotas × papéis** (o que cada papel pode chamar):

| Rota | ALUNO | PROFESSOR | GERENCIADOR |
|---|---|---|---|
| `POST /api/auth/login`, `POST /api/auth/logout`, `/actuator/health` | público | público | público |
| `GET /api/auth/me` | ✅ | ✅ | ✅ |
| `POST /api/alunos` | ❌ | ❌ | ✅ |
| `GET/PUT /api/alunos/{usuarioId}` | só o próprio (`#usuarioId == principal.id`) | ❌ | ✅ (qualquer) |
| `GET /api/programas?filtros`, `GET /api/programas/{id}` | ❌ (gerência) | ❌ | ✅ |
| `GET /api/programas/abertos` | ✅ | ✅ | ✅ |
| `POST/PUT /api/programas`, `POST /{id}/encerrar` | ❌ | ❌ | ✅ |
| `GET /api/editais` (e `/formulario`, `/arquivo`) | ✅ | ✅ | ✅ |
| `POST/PUT /api/editais`, perguntas, exigências, `/{id}/arquivo` | ❌ | ❌ | ✅ |
| `GET /api/usuarios?funcao=` | ✅ | ✅ | ✅ |
| `GET/PUT /api/usuarios/{id}` | só o próprio | só o próprio | ✅ |
| `POST /api/usuarios`, `DELETE /api/usuarios/{id}` | ❌ | ❌ | ✅ |
| `POST /api/submissoes`, `PUT /{id}`, `POST /{id}/enviar`, `GET /minhas` | ✅ | ❌ | ❌ |
| `GET /api/submissoes/{id}` (+ histórico, documentos, PDF) | ✅ dono (RN06) | ❌ | ✅ |
| `PATCH /api/submissoes/{id}/status` (decisão RF16) | ❌ | ❌ | ✅ |
| `GET /api/gerenciador/submissoes` + `exportar-csv` | ❌ | ❌ | ✅ |
| `GET /api/documentos/{id}/download` | ✅ dono | ❌ | ✅ |
| `PATCH /api/documentos/{id}/status` (validação RF15) | ❌ | ❌ | ✅ |
| `DELETE /api/documentos/{id}` | ✅ dono (RN03) | ❌ | ✅ |
| `GET/PATCH /api/notificacoes` | ✅ (próprias) | ✅ (próprias) | ✅ (próprias) |

- **CSRF desligado nesta versão — decisão deliberada.** Front e back são *same-origin* no dev
  (proxy do Vite) e no deploy (Rewrite Rule do Render) e o cookie é `SameSite=Lax`, que já impede
  o envio do cookie em POST cross-site. Ligar CSRF exigiria `CookieCsrfTokenRepository` + header no
  front — um bug clássico de integração a mais sem critério de nota. **Se perguntarem:** "com o
  front em outro domínio de verdade, ligaríamos `CookieCsrfTokenRepository`".
- **CORS não configurado** pela mesma razão (o browser nunca fala com outra origem).

---

## 6. Modelo de dados

O DER v3 está em [`docs/der.dbml`](der.dbml), a auditoria entidade-por-entidade em
[`docs/auditoria-entidades-der.md`](auditoria-entidades-der.md) e as justificativas de mudanças
DER v2 → v3 em [`docs/der-justificativas.md`](der-justificativas.md) — **não** redesenhados aqui.

Resumo: **11 entidades** JPA — `Usuario` (1:1 `Aluno` via `@MapsId`), `ProgramaBolsa`,
`Edital`, `PerguntaEdital`, `ExigenciaEdital`, `Submissao`, `RespostaSubmissao`,
`DocumentoAnexo`, `HistoricoStatus`, `Notificacao` — com as constraints de unicidade
da seção 4 (e-mail, CPF, matrícula, edital número+ano, pergunta/ordem, exigência/tipo,
resposta única, aluno+edital, protocolo). `ddl-auto=update` (D5 do cp3 — migrations ficariam
para a próxima iteração).

---

## 7. O que não está pronto (honestidade)

| Item | Estado | O que dizer na arguição |
|---|---|---|
| Cadastro completo de edital no **front** (perguntas/exigências) | de fora do protótipo (a tela do gerenciador fica só de leitura — Issue #23) | "O fluxo avaliado é o do aluno e o de avaliação; o seed cria os editais prontos" |
| RF13 | resolvido no front (reenvio com observação — Issue #22); o gerenciador decide `PENDENTE_DOCUMENTOS` | demonstrado no fluxo ponta a ponta |
| E-mail nas notificações | apenas in-app (`NotificacaoService` + hook RF17) | "a porta `NotificacaoPort` isola — um `EmailNotificacaoAdapter` entraria sem tocar no service" |
| Telas de PROFESSOR | não existem (o papel é barrado com "em breve") | o protótipo do cp1 não tinha; o back já autoriza as rotas |
| CSRF / CORS | desligados (deliberado) | §5 desta documentação |
| Migrations (Flyway) | `ddl-auto=update` | D5 do cp3 |
| Testes e2e no front (Playwright/Cypress) | de fora — scripts `curl` + gravação cobrem a evidência (Issue #24) | "infra de framework não pontua; os scripts provam" |

> Nota: as issues #22/#23/#24 estavam em revisão quando este documento foi escrito; os fluxos
> citados estão provados nos PRs correspondentes (links nos comentários das issues).

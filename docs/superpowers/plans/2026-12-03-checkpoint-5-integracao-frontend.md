# Checkpoint 5 — Integração Front↔Back (Issues #21–#25) — Plano de Implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (execução nativa,
> conforme método pedido pelo usuário: eu resolvo cada issue e, no final, rodo o agente revisor
> **GPT-6 Luna**). Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Integrar o protótipo front-end (`Mur1love/SGBA-Frontend`) ao back-end real (`sgba-backend`),
fechar as 5 issues do checkpoint 5 (#21→#22→#23→#25→#24), cada uma com PR esperando **aprovação humana**,
e terminar com revisão do agente **GPT-6 Luna**.

**Architecture:** Camada `src/api/**` única no front (cliente `fetch` + `ApiError` + endpoints tipados);
telas trocam mock por endpoints; sessão por cookie `HttpOnly` via proxy do Vite (same-origin); evidências
e2e em `docs/e2e/` no repo do back. Docs de arguição (#25) e ajustes ao vivo em branches do back.

**Tech Stack:** Vite 7 + React 19 + TS strict + Tailwind 4 · Spring Boot 3 (sessão + RBAC) · curl/jq e2e · Playwright (evidências)

**Spec:** Issues #21, #22, #23, #24, #25 no repo `DaviidCarvallho/Sistema-de-Gerenciamento-de-Cadastro-de-Bolsas-e-Auxlios-da-UPE`
(corpos completos citados em `docs/superpowers/plans/2026-11-28-checkpoints-4-5-issues.md`) +
`docs/decisoes-checkpoint3.md` (D1–D9) + `requisitos.md` do front (RF/RN).

## Global Constraints

- **1 issue = 1 branch `feature/issue-N-<tema>` = 1 PR.** PRs das issues de front no repo `Mur1love/SGBA-Frontend`; issues de docs/e2e no repo `sgba-backend`.
- **Gate humano: após abrir cada PR, PARAR e esperar aprovação/merge humano.** Nenhuma issue seguinte começa antes do merge (as dependências do plano já são bloqueios reais).
- Front: `BASE = "/api"` fixo, sem `.env`; `credentials: "include"` em toda request; nenhum `fetch`/`axios` fora de `src/api/**`.
- Erro: `ApiError {status, erro, mensagem}` repete a mensagem do back (formato D2); `401` → redireciona `/login`; `403` → mensagem na tela.
- `npm run build` (tsc strict) sem erro antes de cada commit final; nada de `any`.
- Não quebrar o visual do protótipo (evidência do cp1): troca de **dados**, não de layout; reusar `components/ui.tsx` e tokens do Tailwind.
- Back: credenciais de seed `aluno@upe.br`/`aluno@123`, `professor@upe.br`/`professor@123`, `gerenciador@upe.br`/`gerenciador@123` (BCrypt, Issue #17).
- Contrato público do seed: usuários ids 1–3; programa id 1 (janela aberta); editais A(id 1, aberto), B(id 2, aberto c/ exigências obrigatórias), C(id 3, janela encerrada), D(id 4, sem formulário).
- Ajustes ao vivo (#25): **branches próprias, NÃO entram em main** (`feature/ajuste-a1-validacao`, `feature/ajuste-a2-transicao`), cada uma com 1 arquivo + 1 teste.
- Issue #24: sem framework e2e no front (nada de Playwright/Cypress no projeto front); scripts `curl`+`jq` com `set -euo pipefail` + `assert_status`.

## Review Focus

1. **Upload multipart** — `FormData` não pode ganhar `Content-Type` manual (boundary quebra); o cliente só define header quando body é objeto JSON. Teste: `POST /api/submissoes/{id}/documentos` com PDF real via tela e via script e2e.
2. **Cookie não sai pelo proxy** — 401 no bootstrap (`/api/auth/me`) precisa ser tratado como "deslogado", não como redireção em loop no mount; `client.ts` distingue chamada inicial de redireção. Teste: F5 depois do login mantém a sessão (criterio #21).
3. **Campos derivados do D2** — DTOs do back mudam de nome (`*Momento`, `protocolo`, `observacaoValidacao`); strict TS pega, mas um campo renomeado silenciosamente vira `undefined` na tela. Teste: conferir cada tela contra o DTO real listado na tarefa.
4. **Estados de lista vazia/carregando** — telas sem esses estados quebram a demo quando o back demora; toda tela que carrega lista tem spinner e estado vazio. Teste: rodar com back parado → mensagem de erro exibida, tela não branca.
5. **Remoção do `data/mock.ts`** — arquivo compartilhado entre #22 e #23; cada issue remove só as constantes das suas telas; `grep -rn "data/mock" frontend/src` → vazio só ao fim de #23. Teste: grep a cada tarefa.

---

### Task 0: Ambiente

- [ ] `git pull origin main` nos dois repos (`sgba-backend`, `sgba-frontend` — main já atualizada em 0273651/d1365a5).
- [ ] `cd frontend && npm install` (node_modules já presente; conferir que `npm run build` passa **antes** de mudar qualquer coisa — baseline).
- [ ] Subir o back com seed: `docker compose up -d` (Postgres) + `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.
- [ ] Smoke: `curl -i -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"email":"aluno@upe.br","senha":"aluno@123"}' -c /tmp/opencode/cookie.txt` → 200 + `SESSION=`.

### Task 1: Issue #21 — Front: cliente HTTP + sessão + login real (branch `feature/issue-21-cliente-http` em `Mur1love/SGBA-Frontend`)

**Files:**
- Modify: `frontend/vite.config.ts` (proxy `/api` → `http://localhost:8080`)
- Create: `frontend/src/api/types.ts`, `frontend/src/api/client.ts`, `frontend/src/api/endpoints.ts`
- Modify: `frontend/src/context/AuthContext.tsx`, `frontend/src/pages/Login.tsx`, `frontend/src/App.tsx`
- Modify (só comentário): `frontend/src/data/mock.ts`

**Interfaces (contrato da issue — #22/#23 importam daqui):**
- `client.ts`: `apiGet<T>(path): Promise<T>`, `apiSend<T>(method, path, body?): Promise<T>`, `apiUpload<T>(path, form: FormData): Promise<T>`, `apiDownload(path): Promise<Blob>`, classe `ApiError {status, erro, mensagem}`.
- `endpoints.ts`: `login(email,senha)→Usuario` · `logout()` · `eu()→Usuario` · `listarProgramasAbertos()→Programa[]` · `listarEditais(programaId?)→Edital[]` · `arquivoEdital(id)→Blob` · `formularioEdital(id)→Formulario` · `listarSubmissoesMinhas()→SubmissaoResumo[]` · `detalheSubmissao(id)→SubmissaoDetalhe` · `salvarRascunho(id,dados)→SubmissaoDetalhe` · `criarRascunho(dados)→SubmissaoDetalhe` · `enviarSubmissao(id)→SubmissaoDetalhe` · `historicoSubmissao(id)→EventoHistorico[]` · `anexarDocumento(id,arquivo,tipo,descricao?)→Documento` · `formularioPdf(id)→Blob` · `listarNotificacoes(somenteNaoLidas?)→Notificacao[]` · `marcarLida(id)` · `painelSubmissoes(filtros)→Page<SubmissaoPainel>` · `alterarStatus(id,status,motivo?)→SubmissaoDetalhe` · `validarDocumento(id,status,observacao?)→Documento` · `downloadDocumento(id)→Blob` · `exportarCsv(filtros)→Blob` · `listarProfessores()→Usuario[]` · `detalheAluno(usuarioId)→Aluno` · `salvarAluno(usuarioId,dados)→Aluno` · `listarProgramas(filtros)→Page<Programa>` · `criarPrograma(dados)→Programa` · `salvarPrograma(id,dados)` · `encerrarPrograma(id)` · `listarEditaisPaginado(filtros)→Page<Edital>`.
- `types.ts`: só os campos que as telas usam (fonte: `sgba-backend/src/main/java/br/edu/upe/sgba/dto/*`). `Usuario {id, nome, email, funcao}`; `Role` derivado de `funcao` (`ALUNO|PROFESSOR`→`aluno`, `GERENCIADOR`→`gerenciador`).

**Passos:**

- [ ] Proxy do Vite em `vite.config.ts` (`server.proxy["/api"] → http://localhost:8080`, `changeOrigin`).
- [ ] `client.ts` com `credentials:"include"`, `Content-Type: application/json` só quando body é objeto (nunca em `FormData`), leitura do corpo D2 em não-2xx, `401 → window.location.href="/login"` (exceto em chamadas de bootstrap `eu()`/`login()`, que devolvem o erro para a tela).
- [ ] `AuthContext` real: `login(email,senha)` → `POST /api/auth/login`; bootstrap no mount com `eu()`; estado `loading` para o App não piscar login; `user.funcao` do back; `Role` derivado.
- [ ] `Login.tsx`: remover seletor de papel; campos e-mail/senha, loading, mensagem de erro do back; layout visual intacto.
- [ ] `App.tsx`: `RequireRole` com usuário real; rota "/" conforme `funcao`; **decisão (anotada no PR): PROFESSOR → tela inline "Área do professor em breve"** (não cria arquivo novo, evita 403 de `/api/alunos/{id}`).
- [ ] Hook utilitário `useCarregamento`/componente de estado (loading + erro) reusando o visual de `components/ui.tsx` — **arquivo novo em `src/api/useApiState.ts`** (território da #21; as telas usam a partir de #22/#23).
- [ ] Comentário no topo de `mock.ts`: "mock legado — removido nas Issues #22/#23".
- [ ] Verificar: login real via tela (DevTools: `POST /api/auth/login` 200 + cookie `SESSION`; `GET /api/auth/me` 200; F5 mantém sessão); senha errada → mensagem do back; `grep -rn "fetch(\|axios" frontend/src --include="*.ts*"` → só `src/api/**`; `npm run build` limpo.
- [ ] Commit(s) + push + `gh pr create` no repo do front, corpo com link para a issue do back + evidências. **PARAR — aguardar aprovação humana.**

### Task 2: Issue #22 — Front: telas do aluno na API real (branch `feature/issue-22-aluno-api`)

**Files (exclusivos):** `frontend/src/pages/aluno/**` · `frontend/src/pages/Perfil.tsx` · `frontend/src/data/mock.ts` (só remover `PROGRAMAS`/`EDITAIS`/`SUBMISSOES`)

**Depende de:** #21 **mergeada** (`git merge main` antes de abrir o PR).

**Passos:**

- [ ] `Programas.tsx`: `listarProgramasAbertos()` + `listarEditais(programaId)` por card; estados carregando/vazio/erro; janela encerrada → card bloqueado; `meta` real (`vagas`/`dataLimite`/valor).
- [ ] `Candidatura.tsx` (wizard 5 etapas): etapa 1–2 `detalheAluno/salvarAluno` (snapshot RN09); etapa 3 `listarProfessores()` + `criarRascunho/salvarRascunho`; etapa 4 `formularioEdital(editalId)` + `anexarDocumento` (multipart, `OUTRO`→`descricaoPersonalizada`); etapa 5 `enviarSubmissao` → **exibir protocolo** `#AAAA-XXXX` + `formularioPdf`. Botão "Salvar rascunho" persiste estado (`PUT /api/submissoes/{id}`); retomar: rota `/aluno/candidatura/{id}` carrega `detalheSubmissao`. Erros na tela: `ENVIO_INCOMPLETO` (diz o que falta), `FORA_DO_PRAZO`, `SUBMISSAO_DUPLICADA`, `ARQUIVO_MUITO_GRANDE`, `ARQUIVO_INVALIDO`, `403`.
- [ ] `MinhasSubmissoes.tsx`: `listarSubmissoesMinhas()` + filtro por abas **no cliente**; detalhe + timeline real (`historicoSubmissao`); badge de não lidas (`listarNotificacoes(true)`) + `marcarLida` + deep-link por `submissaoId`; resolver pendência (`PENDENTE_DOCUMENTOS` → reenvio do documento + `observacaoValidacao` exibida).
- [ ] `Perfil.tsx`: `eu()` + `detalheAluno` + `salvarAluno`.
- [ ] `Guias.tsx`: editais de `listarEditais()` (texto de guia pode ficar local).
- [ ] Remover imports de `mock.ts` das 5 telas (só as constantes do aluno).
- [ ] Verificar: fluxo completo com seed (rascunho sobrevive a F5; upload PDF real; envio → protocolo; `ENVIO_INCOMPLETO` no Edital B sem anexos; `FORA_DO_PRAZO` no Edital C; timeline real; badge de notificações); `grep data/mock` nas telas do aluno → vazio; `npm run build` limpo.
- [ ] Commit(s) + push + PR. **PARAR — aguardar aprovação humana.**

### Task 3: Issue #23 — Front: telas do gerenciador na API real (branch `feature/issue-23-gerenciador-api`)

**Files (exclusivos):** `frontend/src/pages/gerenciador/**` · `frontend/src/data/mock.ts` (**apagar o arquivo**)

**Depende de:** #21 **mergeada** (e #22 mergeada para evitar conflito em `mock.ts`).

**Passos:**

- [ ] `Submissoes.tsx` (painel RF14): `painelSubmissoes({status,editalId,programaId,q,page,size,sort})` com paginação real (anterior/próxima via `totalPages`); busca `q`; métricas derivadas no cliente (`?size=1000&status=X` por status); clique → `/gerenciador/avaliar/{id}`.
- [ ] `Avaliar.tsx` (RF15+RF16): `detalheSubmissao` com snapshot (`*Momento`) + dados atuais + `respostas[]` + orientador; documentos com `validarDocumento` (`VALIDO`/`PENDENTE`/`VENCIDO`/`INCOMPLETO`, observação obrigatória nos dois últimos) e `downloadDocumento`; decisão `alterarStatus` (motivo obrigatório em `PENDENTE_DOCUMENTOS`/`INDEFERIDA` → `400 MOTIVO_OBRIGATORIO`; `409 TRANSICAO_INVALIDA` exibido); `formularioPdf`.
- [ ] `Programas.tsx`: listar/criar/editar/encerrar com **datas de janela** nos formulários; `409 PERIODO_JA_ENCERRADO` exibido.
- [ ] `Editais.tsx` (recorte: só leitura): `listarEditaisPaginado` + `formularioEdital` (ver perguntas/exigências) + `arquivoEdital` (PDF).
- [ ] `Relatorios.tsx`: `exportarCsv(filtros)` → blob → `a.download` (mesmos filtros do painel).
- [ ] **Apagar `data/mock.ts`** — `grep -rn "data/mock" frontend/src` → vazio.
- [ ] Verificar: painel com paginação/filtros do banco; decisão `APROVADA` → notificação chega ao aluno; `MOTIVO_OBRIGATORIO` e `TRANSICAO_INVALIDA` na tela; CSV baixa e abre; `npm run build` limpo.
- [ ] Commit(s) + push + PR. **PARAR — aguardar aprovação humana.**

### Task 4: Issue #25 — Documentação + guia de arguição + 2 ajustes ao vivo (repo `sgba-backend`, branch `feature/issue-25-arguicao`)

**Files:** Create `docs/arquitetura.md` · `docs/guia-arguicao.md` · Modify `README.md` (seção "Estado atual") · Branches A1/A2 (1 arquivo + 1 teste cada, **não** entram em main)

**Depende de:** #14 + #16 (mergeadas ✓) — pode rodar em paralelo com Task 3 se necessário.

**Passos:**

- [ ] `docs/arquitetura.md` com as 7 seções da issue (visão geral; camadas; fluxo ponta a ponta de `POST /api/submissoes/{id}/enviar` com o caminho de classes real; **mapa RN01–RN12 → arquivo:método → como verificar**; segurança — sessão/HttpOnly/SameSite, CSRF desligado, RBAC + matriz rotas×papéis, fim do `X-Usuario-Id`; modelo de dados — link para `docs/der.dbml` e auditoria; o que não está pronto).
- [ ] `README.md`: substituir "fase inicial de desenvolvimento" pelo estado real (cp1–cp4 ✓, links, credenciais de dev, como rodar back+front).
- [ ] `docs/guia-arguicao.md`: roteiro cronometrado ≤ 12 min (6 blocos da issue) + seção de perguntas do avaliador com respostas/arquivos.
- [ ] Branch `feature/ajuste-a1-validacao`: limite de tamanho em `descricaoPersonalizada` (DTO/validação RN11) + teste (1 caractere → 400).
- [ ] Branch `feature/ajuste-a2-transicao`: reabrir `INDEFERIDA → EM_ANALISE` na tabela de transições de `SubmissaoService` + teste (200 em vez de 409).
- [ ] Ambas: commitadas a partir da `main` atual, `./mvnw test` verde, comando `git diff` documentado no guia.
- [ ] Branch principal + PR com as docs. **PARAR — aguardar aprovação humana.** (Branches A1/A2: só push, sem PR/merge.)

### Task 5: Issue #24 — Fluxos e2e + evidências visuais (repo `sgba-backend`, branch `feature/issue-24-evidencias-cp5`)

**Files:** Create `docs/e2e/e2e-aluno.sh` · `docs/e2e/e2e-gerenciador.sh` · `docs/e2e/demo-front.md` · `docs/e2e/matriz-evidencias.md` · `docs/e2e/imagens/0*.png` (8–10) · Modify `README.md` (seção cp5 — parágrafo próprio, não o da #17/#25)

**Depende de:** #22 + #23 + #25 **mergeadas** (matriz linka arquivos reais).

**Passos:**

- [ ] `e2e-aluno.sh`: 11 passos da issue com `set -euo pipefail` + `assert_status` + geração de PDF mínimo; roda contra back no ar (seed dev); sai com "OK".
- [ ] `e2e-gerenciador.sh`: 8 passos (validar documento → `PENDENTE_DOCUMENTOS` c/ motivo → `APROVADA` → CSV → notificação do aluno) + "OK".
- [ ] Rodar ambos → log completo com status de cada passo (evidência).
- [ ] `demo-front.md`: roteiro do mouse (login aluno → wizard → envio → protocolo → submissões/timeline/badge → gerenciador → painel → avaliar → decisão → CSV → notificação) + bloco "o que acontece quando dá errado" (sessão expirada → login; payload inválido → mensagem do back).
- [ ] Evidências visuais: Playwright no front rodando (`npm run dev` + back dev) → 8–10 screenshots `docs/e2e/imagens/01-login.png … 10-notificacao.png`; gravação: vídeo curto dos 2 fluxos (se não couber no git, link no README).
- [ ] `matriz-evidencias.md`: 4 critérios do cp5 → arquivo concreto de cada prova.
- [ ] README: seção "Checkpoint 5" (subir back+front juntos, rodar os scripts, links).
- [ ] Commit(s) + push + PR. **PARAR — aguardar aprovação humana.**

### Task 6: Revisor final — agente **GPT-6 Luna** (modelo `opencode-go/gpt-6-luna`)

- [ ] Despachar subagent `general` com **model `opencode-go/gpt-6-luna`** — prompt de revisor: inspecionar as 5 issues fechadas/PRs, os diffs, os critérios de aceite de cada issue e a matriz de evidências; saída: lista de achados (bloqueante/normal/sugestão) com arquivo:linha.
- [ ] Corrigir achados **bloqueantes** (se correção caber no escopo da issue já mergeada → branch de follow-up + PR; se for bug real de script/e2e → ajuste na mesma branch de evidência).
- [ ] Relatório final: estado de cada issue, PRs e evidências; se tudo verde → objetivo cumprido.

## DoD global

- [ ] #21, #22, #23, #25, #24 fechadas (cada PR aprovado por humano antes do merge; issue comentada com o link do PR).
- [ ] `npm run build` limpo no front; `./mvnw test` verde no back (nenhuma regressão).
- [ ] `data/mock.ts` não existe; nenhum `fetch` fora de `src/api/**`.
- [ ] Dois scripts e2e terminam "OK"; matriz de evidências mapeia os 4 critérios.
- [ ] Revisão do GPT-6 Luna executada com achados tratados.

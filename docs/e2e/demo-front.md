
# Demonstração dos fluxos — Checkpoint 5 (roteiro de navegação)

Roteiro de demonstração **no navegador**, com o frontend (`Mur1love/SGBA-Frontend`,
`npm run dev` → `http://localhost:5173`) falando com o backend real (SGBA,
`./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` → `http://localhost:8080`).

Credenciais do seed (dev): `aluno@upe.br` / `aluno@123` e
`gerenciador@upe.br` / `gerenciador@123`.

> **Arquivo para upload durante a demo:** use
> `docs/e2e/tmp/formulario-inscricao.pdf` (ou `docs/e2e/tmp/documento-teste.pdf`) quando
> o wizard pedir anexo. Os scripts `e2e-aluno.sh` e `e2e-gerenciador.sh` geram o PDF
> deles mesmo; na navegação manual, anexe um destes.

## Fluxo do aluno

| # | Onde (rota) | O que fazer com o mouse | Resultado esperado | Captura |
|---|---|---|---|---|
| 1 | `/login` | digitar `aluno@upe.br` / `aluno@123` → **Entrar** | redireciona para a área do aluno | `01-login.png` |
| 2 | `/aluno/programas` | conferir o programa PIBIC com janela aberta → clicar no programa | catálogo lista o programa e os 4 editais do seed (07/2025 aparece **encerrado**) | `02-programas.png` |
| 3 | `/aluno/candidatura/{programaId}` | selecionar o edital 08/2026 → passar pelos passos 1–2 (dados do seed pré-preenchidos) → no passo 3, escolher o orientador e preencher título/resumo/plano | rascunho criado no back (RN10: só professores na lista) | `03-candidatura.png` |
| 4 | `/aluno/candidatura/{programaId}` | no passo 4: responder o formulário do edital e **anexar** o PDF de teste | documento "Enviado · documento-teste.pdf" (RF09) | `04-documentos.png` |
| 5 | `/aluno/candidatura/{programaId}` | passo 5: revisar o snapshot da candidatura → aceitar o termo → **Enviar candidatura** | revisão RN09 + termo de aceite | `05-revisao.png` |
| 6 | `/aluno/candidatura/{programaId}` | conferir a confirmação → **Baixar formulário PDF** | protocolo `#AAAA-XXXX` exibido; PDF do formulário gerado em runtime (Issue #19) | `06-envio-protocolo.png` |
| 7 | `/aluno/submissoes` | conferir a lista de submissões | submissão com protocolo e status **Recebida** | `07-submissoes.png` |
| 8 | `/aluno/submissoes` | abrir os detalhes: conferir a timeline (histórico) | evento "Envio realizado pelo aluno" (RF12) | `08-timeline.png` |
| 9 | `/aluno/submissoes` | abrir o badge de **notificações** | a notificação do envio (`RASCUNHO → RECEBIDA`) aparece (RF17) | `09-notificacoes.png` |

## Fluxo do gerenciador

| # | Onde (rota) | O que fazer com o mouse | Resultado esperado | Captura |
|---|---|---|---|---|
| 10 | `/login` | sair da conta do aluno e entrar como `gerenciador@upe.br` / `gerenciador@123` | painel do gerenciador | `10-login-gerenciador.png` |
| 11 | `/gerenciador/painel` | conferir a submissão do aluno no painel com filtros (RF14) | a submissão com protocolo aparece na lista | `11-painel.png` |
| 12 | `/gerenciador/avaliar/{id}` | abrir a ficha: snapshot do mérito + respostas do formulário | ficha completa renderizada | `12-avaliacao.png` |
| 13 | `/gerenciador/avaliar/{id}` | validar o documento como **VÁLIDO** (RF15) | documento marcado VÁLIDO | `13-validacao.png` |
| 14 | `/gerenciador/avaliar/{id}` | decidir: **Pendente de documentos** com motivo → publicar | status PENDENTE_DOCUMENTOS registrado com motivo (RN04) | `14-decisao-pendente.png` |
| 15 | `/gerenciador/avaliar/{id}` | decidir: **Aprovada** com motivo → publicar | badge Aprovada + histórico atualizado | `15-decisao-aprovada.png`, `16-aprovada.png` |
| 16 | `/gerenciador/relatorios` | exportar **CSV** das submissões (RF18) | download do arquivo `text/csv` com a linha da submissão | `17-relatorios.png` |

## Retorno ao aluno (fecha o ciclo)

| # | Onde (rota) | O que fazer com o mouse | Resultado esperado | Captura |
|---|---|---|---|---|
| 17 | `/aluno/submissoes` | sair do gerenciador, logar como aluno e conferir **notificações** | as notificações da decisão aparecem **com os motivos** (`EM_ANALISE → PENDENTE_DOCUMENTOS`, `PENDENTE_DOCUMENTOS → APROVADA`) (RF17) | `18-notificacao-decisao.png` |

As 18 capturas estão em `docs/e2e/imagens/`; a gravação dos dois fluxos
(3–5 min) vai para `docs/e2e/video/`. A matriz
[`docs/e2e/matriz-evidencias.md`](matriz-evidencias.md) mapeia cada critério do cp5
para o arquivo correspondente.

## O que acontece quando dá errado

Um avaliador que tenta "quebrar" o sistema e não consegue é evidência fortíssima —
no meio da demo, mostrar **2 casos**:

1. **Sessão expirada** — após o logout (ou expiração da sessão do servidor), tentar
   abrir `/aluno/submissoes` direto na URL: o back responde 401 (`NAO_AUTENTICADO`)
   e o front volta para `/login`. Prova que a rota não fica aberta sem sessão.
2. **Payload inválido** — no wizard, tentar enviar sem preencher um campo
   obrigatório (ou com texto acima do limite): a **mensagem de erro do backend**
   (`VALIDACAO_FALHOU`, com a lista de campos) aparece na tela. Prova que a
   validação é do back, não só do front.

Bônus (se houver tempo): logado como **aluno**, tentar abrir
`/gerenciador/painel` — o back responde 403 (`PERMISSAO_INSUFICIENTE`) e a tela
não carrega (Issue #16).

## Observação

A demonstração deve evidenciar a integração entre frontend e backend: os dados
preenchidos no navegador aparecem nas respostas da API (network do DevTools),
persistem no PostgreSQL e voltam na próxima tela — é isso que a gravação de
tela precisa mostrar.

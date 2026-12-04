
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
| 2 | `/aluno/programas` | conferir o programa PIBIC com janela aberta → clicar no programa | catálogo lista o programa do seed | `02-programas.png` |
| 3 | `/aluno/candidatura/{programaId}` | preencher o wizard (dados, projeto, respostas do formulário) → salvar **rascunho** | rascunho criado (status RASCUNHO) | `03-candidatura.png` |
| 4 | `/aluno/candidatura/{programaId}` | anexar o PDF de teste → marcar o aceite do termo → **Enviar** | protocolo `#AAAA-XXXX` exibido na tela | `04-envio.png` |
| 5 | `/aluno/submissoes` | abrir a submissão enviada: conferir timeline (histórico) e o badge de notificações | status RECEBIDA + evento "enviada" | `05-submissoes.png` |
| 6 | `/aluno/submissoes` | baixar/visualizar o **formulário em PDF** da inscrição | PDF do formulário (Issue #19) abre no navegador | `06-pdf.png` |

## Fluxo do gerenciador

| # | Onde (rota) | O que fazer com o mouse | Resultado esperado | Captura |
|---|---|---|---|---|
| 7 | `/login` | sair da conta do aluno e entrar como `gerenciador@upe.br` / `gerenciador@123` | painel do gerenciador | `07-login-gerenciador.png` |
| 8 | `/gerenciador/painel` | conferir a submissão do aluno no painel (RF14) | a submissão com protocolo aparece na lista | `08-painel.png` |
| 9 | `/gerenciador/avaliar/{id}` | abrir a ficha: snapshot do mérito + respostas do formulário | ficha completa renderizada | `09-avaliacao.png` |
| 10 | `/gerenciador/avaliar/{id}` | validar o documento como **VÁLIDO** (RF15) | documento marcado VÁLIDO | `10-validacao.png` |
| 11 | `/gerenciador/avaliar/{id}` | decidir: pendenciar **com motivo** (RN04) e depois **aprovar** | status APROVADA registrado com motivo | `11-decisao.png` |
| 12 | `/gerenciador/relatorios` | exportar **CSV** das submissões (RF18) | download do arquivo `text/csv` | `12-csv.png` |

## Retorno ao aluno (fecha o ciclo)

| # | Onde (rota) | O que fazer com o mouse | Resultado esperado | Captura |
|---|---|---|---|---|
| 13 | `/aluno/submissoes` | sair do gerenciador, logar como aluno e conferir **notificações** | a notificação da decisão (`... → APROVADA`) aparece (RF17) | `13-notificacao.png` |
| 14 | `/aluno/submissoes` | conferir a timeline atualizada da submissão | histórico mostra RECEBIDA → EM_ANALISE → PENDENTE_DOCUMENTOS → APROVADA | `14-timeline.png` |

As capturas (14 no total) vão para `docs/e2e/imagens/`; a gravação dos dois fluxos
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

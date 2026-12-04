
# Matriz de evidências — Checkpoint 5

Mapeia cada critério do cp5 para a prova concreta de onde ela está.

## Os 4 critérios do checkpoint

| Critério | Evidência | Arquivo |
|---|---|---|
| Front (IA) integrado ao back-end real | vídeo + 14 capturas + `e2e-aluno.sh`/`e2e-gerenciador.sh` contra o back no ar | `docs/e2e/video/`, `docs/e2e/imagens/`, `docs/e2e/*.sh` |
| Principais fluxos do Figma funcionam ponta a ponta | os 2 scripts e2e + o roteiro de navegação com as rotas reais | `docs/e2e/e2e-aluno.sh`, `docs/e2e/e2e-gerenciador.sh`, `docs/e2e/demo-front.md` |
| Explicação da arquitetura | arquitetura documentada + guia de arguição | `docs/arquitetura.md`, `docs/guia-arguicao.md` (Issue #25) |
| Ajuste ao vivo durante a arguição | 2 branches preparadas + o comando | `docs/guia-arguicao.md` (Issue #25) |

## Índice das capturas (`docs/e2e/imagens/`)

| ID | Fluxo | Captura |
|---|---|---|
| E01 | Login do aluno | `01-login.png` |
| E02 | Programas disponíveis | `02-programas.png` |
| E03 | Formulário/wizard da inscrição | `03-candidatura.png` |
| E04 | Envio da inscrição (protocolo `#AAAA-XXXX`) | `04-envio.png` |
| E05 | Minhas submissões | `05-submissoes.png` |
| E06 | PDF do formulário (Issue #19) | `06-pdf.png` |
| E07 | Login do gerenciador | `07-login-gerenciador.png` |
| E08 | Painel do gerenciador (RF14) | `08-painel.png` |
| E09 | Ficha da submissão (snapshot + respostas) | `09-avaliacao.png` |
| E10 | Validação do documento (RF15) | `10-validacao.png` |
| E11 | Decisão com motivo (RF16/RN04) | `11-decisao.png` |
| E12 | Exportação CSV (RF18) | `12-csv.png` |
| E13 | Notificação da decisão no aluno (RF17) | `13-notificacao.png` |
| E14 | Timeline completa do fluxo (RF12) | `14-timeline.png` |
| E15 | Os dois fluxos gravados sem erro visível | `video/` |

A ordem e o conteúdo de cada passo estão no roteiro
[`demo-front.md`](demo-front.md).

## Scripts automatizados (prova por API, `curl` + `jq`)

- `e2e-aluno.sh` — login → programas abertos → formulário → rascunho → respostas +
  termo → documento → envio (protocolo) → minhas submissões → histórico →
  notificações → PDF do formulário. **14 passos, termina com `OK` e exit 0.**
- `e2e-gerenciador.sh` — login → painel (RF14) → ficha → validação do documento
  (RF15) → EM_ANALISE (RF16) → RN04 provada (pendência sem motivo → 400) →
  PENDENTE_DOCUMENTOS com motivo → APROVADA com motivo → CSV (RF18) →
  notificação da decisão no aluno (RF17). **11 passos, termina com `OK` e exit 0.**

Ambos falham com mensagem clara no primeiro passo errado (`set -euo pipefail`).
O gerenciador exige uma submissão em RECEBIDA — rode `e2e-aluno.sh` antes.

## Critério de validação

Uma evidência é válida quando demonstra o fluxo correspondente funcionando de
verdade: integração front ↔ back (dados aparecem na rede do DevTools e
persistem no PostgreSQL) e API respondendo conforme o contrato
(`{status, erro, mensagem}` do D2).

> **Pendente antes da entrega final:** subir as 14 capturas em `imagens/` e a
> gravação em `video/` — seguem o roteiro de `demo-front.md`.

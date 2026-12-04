
# Matriz de evidências — Checkpoint 5

Mapeia cada critério do cp5 para a prova concreta de onde ela está.

## Os 4 critérios do checkpoint

| Critério | Evidência | Arquivo |
|---|---|---|
| Front (IA) integrado ao back-end real | vídeo + 18 capturas + `e2e-aluno.sh`/`e2e-gerenciador.sh` contra o back no ar | `docs/e2e/video/`, `docs/e2e/imagens/`, `docs/e2e/*.sh` |
| Principais fluxos do Figma funcionam ponta a ponta | os 2 scripts e2e + o roteiro de navegação com as rotas reais | `docs/e2e/e2e-aluno.sh`, `docs/e2e/e2e-gerenciador.sh`, `docs/e2e/demo-front.md` |
| Explicação da arquitetura | arquitetura documentada + guia de arguição | `docs/arquitetura.md`, `docs/guia-arguicao.md` (Issue #25) |
| Ajuste ao vivo durante a arguição | 2 branches preparadas + o comando | `docs/guia-arguicao.md` (Issue #25) |

## Índice das capturas (`docs/e2e/imagens/`, fluxo real no navegador)

| ID | Fluxo | Captura |
|---|---|---|
| E01 | Login do aluno | `01-login.png` |
| E02 | Programas com janela aberta (catálogo com dados do seed) | `02-programas.png` |
| E03 | Wizard da candidatura (edital, orientador RN10, projeto) | `03-candidatura.png` |
| E04 | Formulário do edital (respostas) + upload do documento | `04-documentos.png` |
| E05 | Revisão da candidatura (snapshot RN09) | `05-revisao.png` |
| E06 | Envio com protocolo `#2026-0001` (RN02) | `06-envio-protocolo.png` |
| E07 | Minhas submissões (lista com protocolo e status) | `07-submissoes.png` |
| E08 | Timeline da submissão (RF12) | `08-timeline.png` |
| E09 | Inbox do aluno: notificação do envio (RF17) | `09-notificacoes.png` |
| E10 | Login do gerenciador | `10-login-gerenciador.png` |
| E11 | Painel do gerenciador com filtros (RF14) | `11-painel.png` |
| E12 | Ficha da submissão (snapshot + respostas + termo) | `12-avaliacao.png` |
| E13 | Validação do documento como VÁLIDO (RF15) | `13-validacao.png` |
| E14 | Pendenciamento **com motivo** (RF16/RN04) | `14-decisao-pendente.png` |
| E15 | Aprovação **com motivo** (RF16) | `15-decisao-aprovada.png` |
| E16 | Badge Aprovada + histórico atualizado | `16-aprovada.png` |
| E17 | Exportação CSV (RF18) | `17-relatorios.png` |
| E18 | Notificação da decisão com motivo no aluno (RF17) | `18-notificacao-decisao.png` |
| E19 | Os dois fluxos gravados sem erro visível | `video/` |

A ordem e o conteúdo de cada passo estão no roteiro
[`demo-front.md`](demo-front.md). Durante o walkthrough os artefatos reais
gerados pelo back também foram conferidos: `formulario-#2026-0001.pdf`
(PDF 1.5, 1 página — Issue #19) e `submissoes.csv`
(`#2026-0001;Maria da Silva;...;APROVADA` — RF18).

## Scripts automatizados (prova por API, `curl` + `jq`)

- `e2e-aluno.sh` — login → programas abertos → formulário → rascunho → respostas +
  termo → documento → envio (protocolo `#AAAA-XXXX`) → minhas submissões → histórico →
  notificações → PDF do formulário. **14 passos, termina com `OK` e exit 0.**
- `e2e-gerenciador.sh` — login → painel (RF14, filtrado por edital e ordenado) → ficha →
  validação do documento (RF15) → EM_ANALISE (RF16) → RN04 provada (pendência sem
  motivo → 400 `MOTIVO_OBRIGATORIO`) → PENDENTE_DOCUMENTOS com motivo → APROVADA com
  motivo → CSV com prova de conteúdo (RF18) → notificação da decisão no aluno (RF17).
  **11 passos, termina com `OK` e exit 0.**

Ambos falham com mensagem clara no primeiro passo errado (`set -euo pipefail`).
O gerenciador exige uma submissão em RECEBIDA — rode `e2e-aluno.sh` antes.

## Critério de validação

Uma evidência é válida quando demonstra o fluxo correspondente funcionando de
verdade: integração front ↔ back (dados aparecem na rede do DevTools e
persistem no PostgreSQL) e API respondendo conforme o contrato
(`{status, erro, mensagem}` do D2).

> **Pendente antes da entrega final:** a gravação de 3–5 min em `video/`
> (E19) — as 18 capturas de `imagens/` já estão no repositório e seguem o
> roteiro de `demo-front.md`.

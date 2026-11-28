# AGENTS.md — regras para agentes de IA neste repositório

Este arquivo vale para qualquer agente (OpenCode, Claude Code, Codex, Copilot, Cursor...) que trabalhe neste repositório.

## Atribuição em commits

- **Nunca** adicione trailers de coautoria/assistência de IA por conta própria:
  `Co-Authored-By: Claude ...`, `Co-Authored-By: GPT ...`, `Assisted-by: ...`, `Generated-by: ...` etc.
  O autor do commit é quem assina o `git config` — o trailer é a **única** marca de participação de IA, e ele
  só pode existir se for verdadeiro e **pedido explicitamente** pelo humano.
- Se o humano pedir a atribuição, use o **modelo real da sessão** (ex.: `DeepSeek V4.1 Flash`), nunca um
  nome de modelo fixo herdado de outro contexto.
- O hook `.githooks/commit-msg` **bloqueia** trailers de IA (lista em `AGENTS.md`/hook). Para um caso
  intencional, use `git commit --no-verify` — mas isso deve ser a exceção, não o padrão.
- Para ativar o hook em um clone novo: `git config core.hooksPath .githooks`

## Convenções do projeto (não duplicar aqui)

As decisões técnicas e o padrão de PR estão em:

- `docs/decisoes-checkpoint3.md` — D1–D9 (camadas, DTOs, erros D2, branch/PR)
- `docs/superpowers/plans/` — planos das iterações (issues, ondas, dependências)
- `docs/arquitetura.md` — arquitetura e mapa das regras de negócio (quando existir, Issue #25)

Regra de ouro já adotada pelo time: **1 issue = 1 branch `feature/issue-N-<tema>` = 1 PR**.

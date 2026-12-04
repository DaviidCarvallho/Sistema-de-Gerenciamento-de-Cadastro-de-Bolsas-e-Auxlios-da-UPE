
# Demonstração dos fluxos — Checkpoint 5

## Objetivo

Demonstrar os principais fluxos ponta a ponta do SGBA, utilizando a interface frontend integrada ao backend e os dados persistidos no banco de dados.

## Fluxo do aluno

1. Acessar a tela de login.
2. Entrar com as credenciais de aluno.
3. Consultar os programas disponíveis.
4. Selecionar um edital aberto.
5. Visualizar e preencher o formulário de inscrição.
6. Salvar a submissão como rascunho.
7. Anexar os documentos exigidos.
8. Aceitar o termo e enviar a inscrição.
9. Conferir o protocolo gerado.
10. Consultar minhas inscrições, histórico e notificações.
11. Visualizar ou baixar o formulário em PDF.

## Fluxo do gerenciador

1. Acessar a tela de login.
2. Entrar com as credenciais de gerenciador.
3. Consultar a lista de submissões recebidas.
4. Abrir os detalhes de uma inscrição.
5. Avaliar e validar os documentos.
6. Atualizar o status da submissão.
7. Consultar a exportação CSV.
8. Verificar as notificações geradas para o aluno.

## Tratamento de situações de erro

Durante a demonstração, também devem ser observados:

- Sessão expirada: o usuário deve retornar à tela de login.
- Dados inválidos: a API deve retornar uma resposta de erro adequada.
- Requisição não autorizada: o acesso deve ser impedido.

## Evidências visuais

As capturas de tela dos fluxos devem ser armazenadas em `docs/e2e/imagens/`.

A gravação da demonstração deve ser armazenada em `docs/e2e/video/`.

## Observação

A demonstração deve evidenciar a integração entre frontend e backend, incluindo as respostas da API e a persistência dos dados.

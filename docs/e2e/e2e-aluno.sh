
#!/usr/bin/env bash
set -euo pipefail

# SGBA - Issue #24
# Fluxo ponta a ponta do aluno

BASE_URL="${BASE_URL:-http://localhost:8080}"
EMAIL="${ALUNO_EMAIL:-aluno@upe.br}"
SENHA="${ALUNO_SENHA:-aluno@123}"
EDITAL_ID="${EDITAL_ID:-1}"
ORIENTADOR_ID="${ORIENTADOR_ID:-2}"

COOKIE_FILE="$(mktemp)"
BODY_FILE="$(mktemp)"
PDF_FILE="$(mktemp)"
HEADER_FILE="$(mktemp)"

trap 'rm -f "$COOKIE_FILE" "$BODY_FILE" "$PDF_FILE" "$HEADER_FILE"' EXIT

falha() {
    echo "[ERRO] $1"
    if [[ -s "$BODY_FILE" ]]; then
        cat "$BODY_FILE"
        echo
    fi
    exit 1
}

ok() {
    echo "[OK] $1"
}

request() {
    local metodo="$1"
    local endpoint="$2"
    local esperado="$3"
    shift 3

    local status

    status=$(curl -sS \
        -X "$metodo" \
        -b "$COOKIE_FILE" \
        -c "$COOKIE_FILE" \
        -o "$BODY_FILE" \
        -w '%{http_code}' \
        "$@" \
        "${BASE_URL}${endpoint}") || falha "Falha de conexão: $endpoint"

    echo "HTTP $status - $metodo $endpoint"

    if [[ "$status" != "$esperado" ]]; then
        falha "Esperado HTTP $esperado, recebido HTTP $status em $endpoint"
    fi
}

json() {
    jq -e "$1" "$BODY_FILE" >/dev/null ||
        falha "Resposta JSON inesperada."
}

echo "======================================"
echo " SGBA - E2E DO ALUNO"
echo "======================================"

for ferramenta in curl jq; do
    command -v "$ferramenta" >/dev/null 2>&1 ||
        falha "Ferramenta obrigatória não encontrada: $ferramenta"
done

# 1. Login
echo
echo "[1] Login do aluno"

request POST "/api/auth/login" "200" \
    -H "Content-Type: application/json" \
    -d "{\"email\":\"$EMAIL\",\"senha\":\"$SENHA\"}"

ok "Login realizado."

# 2. Consultar programas abertos
echo
echo "[2] Consultar programas abertos"

request GET "/api/programas/abertos" "200"
json 'type == "array" and length > 0'

ok "Programas abertos consultados."

# 3. Consultar formulário do edital
echo
echo "[3] Consultar formulário do edital $EDITAL_ID"

request GET "/api/editais/${EDITAL_ID}/formulario" "200"
json '.perguntas and .exigencias'

PERGUNTAS=$(jq '.perguntas | length' "$BODY_FILE")

if [[ "$PERGUNTAS" -eq 0 ]]; then
    falha "O edital não possui perguntas."
fi

RESPOSTAS=$(jq -c '
    [.perguntas[] | {
        perguntaId: .id,
        respostaTexto: "Resposta automatizada para teste ponta a ponta."
    }]
' "$BODY_FILE")

echo "Perguntas encontradas: $PERGUNTAS"

# 4. Criar rascunho
echo
echo "[4] Criar rascunho"

CRIACAO=$(jq -n \
    --argjson editalId "$EDITAL_ID" \
    --argjson orientadorId "$ORIENTADOR_ID" \
    '{
        editalId: $editalId,
        tituloProjeto: "Projeto de pesquisa E2E",
        projetoResumo: "Resumo do projeto de teste ponta a ponta.",
        planoTrabalho: "Etapas e atividades do projeto de teste.",
        orientadorId: $orientadorId
    }')

request POST "/api/submissoes" "201" \
    -H "Content-Type: application/json" \
    -d "$CRIACAO"

SUBMISSAO_ID=$(jq -r '.id' "$BODY_FILE")

[[ -n "$SUBMISSAO_ID" && "$SUBMISSAO_ID" != "null" ]] ||
    falha "Não foi possível obter o ID da submissão."

ok "Rascunho criado: ID $SUBMISSAO_ID"

# 5. Atualizar rascunho e respostas
echo
echo "[5] Atualizar rascunho e respostas"

ATUALIZACAO=$(jq -n \
    --argjson respostas "$RESPOSTAS" \
    --argjson orientadorId "$ORIENTADOR_ID" \
    '{
        tituloProjeto: "Projeto de pesquisa E2E",
        projetoResumo: "Resumo atualizado pelo teste ponta a ponta.",
        planoTrabalho: "Plano de trabalho atualizado pelo teste.",
        orientadorId: $orientadorId,
        respostas: $respostas,
        termoAceite: true
    }')

request PUT "/api/submissoes/${SUBMISSAO_ID}" "200" \
    -H "Content-Type: application/json" \
    -d "$ATUALIZACAO"

ok "Rascunho e respostas atualizados."

# 6. Preparar PDF de teste (fixture commitada; geração mínima como fallback)
echo
echo "[6] Preparar documento PDF"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PDF_FIXTURE="$SCRIPT_DIR/tmp/documento-teste.pdf"

if [[ -s "$PDF_FIXTURE" ]]; then
    cp "$PDF_FIXTURE" "$PDF_FILE"
    ok "PDF de teste copiado do repositório ($SCRIPT_DIR/tmp/documento-teste.pdf)."
else
    printf '%s\n' \
        '%PDF-1.4' \
        '1 0 obj << /Type /Catalog >> endobj' \
        'trailer << /Root 1 0 R >>' \
        '%%EOF' > "$PDF_FILE"
    ok "Arquivo PDF de teste gerado (fallback mínimo)."
fi

# 7. Enviar documento
echo
echo "[7] Enviar documento da submissão"

request POST "/api/submissoes/${SUBMISSAO_ID}/documentos" "201" \
    -F "arquivo=@${PDF_FILE};filename=documento-teste.pdf;type=application/pdf" \
    -F "tipoDocumento=HISTORICO_ESCOLAR"

DOCUMENTO_ID=$(jq -r '.id' "$BODY_FILE")

[[ -n "$DOCUMENTO_ID" && "$DOCUMENTO_ID" != "null" ]] ||
    falha "Não foi possível obter o ID do documento."

ok "Documento enviado: ID $DOCUMENTO_ID"

# 8. Consultar detalhes da submissão
echo
echo "[8] Consultar detalhes da submissão"

request GET "/api/submissoes/${SUBMISSAO_ID}" "200"
json '.id == '"$SUBMISSAO_ID"

ok "Detalhes consultados."

# 9. Enviar submissão
echo
echo "[9] Enviar submissão"

request POST "/api/submissoes/${SUBMISSAO_ID}/enviar" "200"

PROTOCOLO=$(jq -r '.protocolo' "$BODY_FILE")
STATUS=$(jq -r '.status' "$BODY_FILE")

[[ -n "$PROTOCOLO" && "$PROTOCOLO" != "null" ]] ||
    falha "A submissão foi enviada sem protocolo."

[[ "$PROTOCOLO" =~ ^#[0-9]{4}-[0-9]{4}$ ]] ||
    falha "Protocolo fora do formato #AAAA-XXXX: $PROTOCOLO"

[[ "$STATUS" == "RECEBIDA" ]] ||
    falha "Status inesperado após envio: $STATUS"

ok "Submissão enviada. Protocolo: $PROTOCOLO"

# 10. Consultar minhas submissões
echo
echo "[10] Consultar minhas submissões"

request GET "/api/submissoes/minhas" "200"
json 'type == "array"'

ok "Lista de submissões consultada."

# 11. Consultar histórico
echo
echo "[11] Consultar histórico"

request GET "/api/submissoes/${SUBMISSAO_ID}/historico" "200"
json 'type == "array"'

ok "Histórico consultado."

# 12. Consultar notificações
echo
echo "[12] Consultar notificações"

request GET "/api/notificacoes" "200"
json 'type == "array"'

ok "Notificações consultadas."

# 13. Consultar notificações não lidas
echo
echo "[13] Consultar notificações não lidas"

request GET "/api/notificacoes?somenteNaoLidas=true" "200"
json 'type == "array"'

ok "Notificações não lidas consultadas."

# 14. Baixar PDF da inscrição
echo
echo "[14] Baixar PDF da inscrição"

STATUS_PDF=$(curl -sS \
    -b "$COOKIE_FILE" \
    -c "$COOKIE_FILE" \
    -D "$HEADER_FILE" \
    -o "$PDF_FILE" \
    -w '%{http_code}' \
    "${BASE_URL}/api/submissoes/${SUBMISSAO_ID}/formulario-pdf") ||
    falha "Falha ao baixar PDF da inscrição."

echo "HTTP $STATUS_PDF - GET /api/submissoes/${SUBMISSAO_ID}/formulario-pdf"

[[ "$STATUS_PDF" == "200" ]] ||
    falha "Não foi possível baixar o PDF da inscrição."

grep -Eqi 'Content-Type: application/pdf' "$HEADER_FILE" ||
    falha "A resposta não possui Content-Type application/pdf."

[[ -s "$PDF_FILE" ]] ||
    falha "O PDF retornado está vazio."

ok "PDF da inscrição gerado e baixado."

echo
echo "======================================"
echo " FLUXO E2E DO ALUNO CONCLUÍDO"
echo "======================================"
echo "Submissão: $SUBMISSAO_ID"
echo "Documento: $DOCUMENTO_ID"
echo "Protocolo: $PROTOCOLO"
echo "Status: $STATUS"
echo "======================================"

#!/usr/bin/env bash
set -euo pipefail

# SGBA - Issue #24
# Fluxo ponta a ponta do gerenciador (RF14/RF15/RF16/RF17, RN04)
#
# Pré-requisito: existe uma submissão em RECEBIDA — rode o e2e-aluno.sh
# antes (ou informe SUBMISSAO_ID no ambiente). O painel é filtrado por
# EDITAL_ID e ordenado por criadoEm desc, então a submissão escolhida é
# a mais recente do edital — em banco dev compartilhado, prefira passar
# SUBMISSAO_ID explicitamente.

BASE_URL="${BASE_URL:-http://localhost:8080}"
GERENCIADOR_EMAIL="${GERENCIADOR_EMAIL:-gerenciador@upe.br}"
GERENCIADOR_SENHA="${GERENCIADOR_SENHA:-gerenciador@123}"
ALUNO_EMAIL="${ALUNO_EMAIL:-aluno@upe.br}"
ALUNO_SENHA="${ALUNO_SENHA:-aluno@123}"
EDITAL_ID="${EDITAL_ID:-1}"
SUBMISSAO_ID="${SUBMISSAO_ID:-}"

COOKIE_GER="$(mktemp)"
COOKIE_ALUNO="$(mktemp)"
BODY_FILE="$(mktemp)"
HEADER_FILE="$(mktemp)"

trap 'rm -f "$COOKIE_GER" "$COOKIE_ALUNO" "$BODY_FILE" "$HEADER_FILE"' EXIT

# O request() usa COOKIE_FILE; os dois logins abaixo alternam o alvo do cookie.
COOKIE_FILE="$COOKIE_GER"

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
echo " SGBA - E2E DO GERENCIADOR"
echo "======================================"

for ferramenta in curl jq; do
    command -v "$ferramenta" >/dev/null 2>&1 ||
        falha "Ferramenta obrigatória não encontrada: $ferramenta"
done

# 1. Login
echo
echo "[1] Login do gerenciador"

request POST "/api/auth/login" "200" \
    -H "Content-Type: application/json" \
    -d "{\"email\":\"$GERENCIADOR_EMAIL\",\"senha\":\"$GERENCIADOR_SENHA\"}"

ok "Login realizado."

# 2. Consultar painel do gerenciador
echo
echo "[2] Consultar submissões no painel (RF14)"

request GET "/api/gerenciador/submissoes?status=RECEBIDA&editalId=${EDITAL_ID}&sort=criadoEm,desc&page=0&size=5" "200"
json '.content and (.content | type == "array")'

if [[ -z "$SUBMISSAO_ID" ]]; then
    SUBMISSAO_ID=$(jq -r '.content[0].id // empty' "$BODY_FILE")

    [[ -n "$SUBMISSAO_ID" ]] ||
        falha "Nenhuma submissão em RECEBIDA no painel. Rode o e2e-aluno.sh antes."
fi

ok "Submissão a avaliar: ID $SUBMISSAO_ID"

# 3. Consultar ficha da submissão
echo
echo "[3] Consultar ficha da submissão"

request GET "/api/submissoes/${SUBMISSAO_ID}" "200"
json '.id == '"$SUBMISSAO_ID"' and (.respostas | type == "array") and .status == "RECEBIDA"'

PROTOCOLO=$(jq -r '.protocolo' "$BODY_FILE")

ok "Ficha consultada. Protocolo: $PROTOCOLO"

# 4. Listar documentos da submissão
echo
echo "[4] Listar documentos da submissão"

request GET "/api/submissoes/${SUBMISSAO_ID}/documentos" "200"

jq -e 'type == "array" and length > 0' "$BODY_FILE" >/dev/null ||
    falha "A submissão não tem documentos anexados. Rode o e2e-aluno.sh antes."

DOCUMENTO_ID=$(jq -r '.[0].id' "$BODY_FILE")

ok "Documento a validar: ID $DOCUMENTO_ID"

# 5. Validar o documento
echo
echo "[5] Validar documento como VÁLIDO (RF15)"

request PATCH "/api/documentos/${DOCUMENTO_ID}/status" "200" \
    -H "Content-Type: application/json" \
    -d '{"statusValidacao":"VALIDO"}'
json '.statusValidacao == "VALIDO"'

ok "Documento validado."

# 6. Transição ponte para EM ANÁLISE (RF16: RECEBIDA só sai para EM_ANALISE)
echo
echo "[6] Mudar status para EM_ANALISE (RF16)"

request PATCH "/api/submissoes/${SUBMISSAO_ID}/status" "200" \
    -H "Content-Type: application/json" \
    -d '{"novoStatus":"EM_ANALISE"}'
json '.status == "EM_ANALISE"'

ok "Submissão em análise."

# 7. Prova negativa da RN04 — pendência SEM motivo deve ser rejeitada
echo
echo "[7] RN04: PENDENTE_DOCUMENTOS sem motivo → 400"

request PATCH "/api/submissoes/${SUBMISSAO_ID}/status" "400" \
    -H "Content-Type: application/json" \
    -d '{"novoStatus":"PENDENTE_DOCUMENTOS"}'
json '.erro == "MOTIVO_OBRIGATORIO"'

ok "Bloqueio da RN04 provado (motivo é obrigatório)."

# 8. Pendenciar com motivo (RN04)
echo
echo "[8] Mudar status para PENDENTE_DOCUMENTOS com motivo (RN04)"

request PATCH "/api/submissoes/${SUBMISSAO_ID}/status" "200" \
    -H "Content-Type: application/json" \
    -d '{"novoStatus":"PENDENTE_DOCUMENTOS","motivo":"Pendência registrada pelo teste ponta a ponta."}'
json '.status == "PENDENTE_DOCUMENTOS"'

ok "Submissão pendenciada com motivo."

# 9. Aprovar com motivo
echo
echo "[9] Mudar status para APROVADA com motivo"

request PATCH "/api/submissoes/${SUBMISSAO_ID}/status" "200" \
    -H "Content-Type: application/json" \
    -d '{"novoStatus":"APROVADA","motivo":"Decisão final registrada pelo teste ponta a ponta."}'
json '.status == "APROVADA"'

ok "Submissão aprovada."

# 10. Exportar CSV
echo
echo "[10] Exportar submissões em CSV (RF18)"

CSV_INFO=$(curl -sS \
    -b "$COOKIE_FILE" \
    -D "$HEADER_FILE" \
    -o /dev/null \
    -w '%{http_code} %{size_download}' \
    "${BASE_URL}/api/gerenciador/submissoes/exportar-csv") ||
    falha "Falha de conexão na exportação CSV."

CSV_STATUS="${CSV_INFO%% *}"
CSV_BYTES="${CSV_INFO##* }"

echo "HTTP $CSV_STATUS - GET /api/gerenciador/submissoes/exportar-csv ($CSV_BYTES bytes)"

[[ "$CSV_STATUS" == "200" ]] ||
    falha "Exportação CSV retornou HTTP $CSV_STATUS."

[[ "$CSV_BYTES" -gt 0 ]] ||
    falha "A exportação CSV veio vazia (0 bytes)."

grep -Eqi 'Content-Type: text/csv' "$HEADER_FILE" ||
    falha "A exportação não retornou Content-Type text/csv."

ok "Exportação CSV realizada ($CSV_BYTES bytes)."

# 11. Notificação da decisão chegou ao aluno (RF17) — login como aluno
echo
echo "[11] Conferir notificação da decisão (RF17, como aluno)"

COOKIE_FILE="$COOKIE_ALUNO"

request POST "/api/auth/login" "200" \
    -H "Content-Type: application/json" \
    -d "{\"email\":\"$ALUNO_EMAIL\",\"senha\":\"$ALUNO_SENHA\"}"

request GET "/api/notificacoes" "200"
json 'type == "array"'

DECISAO_NOTIFICADA=$(jq --argjson sid "$SUBMISSAO_ID" \
    'any(.[]; .submissaoId == $sid and (.mensagem | contains("APROVADA")))' "$BODY_FILE")

[[ "$DECISAO_NOTIFICADA" == "true" ]] ||
    falha "A notificação da decisão (APROVADA) não chegou ao aluno (RF17)."

ok "Notificação da decisão recebida pelo aluno."

echo
echo "======================================"
echo " FLUXO E2E DO GERENCIADOR CONCLUÍDO"
echo "======================================"
echo "Submissão: $SUBMISSAO_ID"
echo "Documento: $DOCUMENTO_ID"
echo "Status final: APROVADA"
echo "======================================"

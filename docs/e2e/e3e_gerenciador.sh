
#!/usr/bin/env bash

set -euo pipefail

# ==========================================
# SGBA - Issue #24
# Fluxo E2E do gerenciador
# ==========================================

BASE_URL="${BASE_URL:-http://localhost:8080}"
EMAIL="${GERENCIADOR_EMAIL:-gerenciador@upe.br}"
SENHA="${GERENCIADOR_SENHA:-gerenciador@123}"

COOKIE_FILE="$(mktemp)"
trap 'rm -f "$COOKIE_FILE"' EXIT

echo "=========================================="
echo " INICIANDO E2E - FLUXO DO GERENCIADOR"
echo "=========================================="

for ferramenta in curl jq; do
    if ! command -v "$ferramenta" >/dev/null 2>&1; then
        echo "ERRO: ferramenta '$ferramenta' não encontrada."
        exit 1
    fi
done

request() {
    local metodo="$1"
    local endpoint="$2"
    local esperado="$3"
    shift 3

    local resposta
    local status

    resposta=$(curl -sS \
        -X "$metodo" \
        -b "$COOKIE_FILE" \
        -c "$COOKIE_FILE" \
        -w '\n%{http_code}' \
        "$@" \
        "${BASE_URL}${endpoint}")

    status=$(printf '%s\n' "$resposta" | tail -n 1)
    resposta=$(printf '%s\n' "$resposta" | sed '$d')

    echo "HTTP $status - $metodo $endpoint" >&2

    if [[ "$status" != "$esperado" ]]; then
        echo "ERRO: esperado HTTP $esperado, recebido HTTP $status"
        echo "$resposta"
        exit 1
    fi

    printf '%s' "$resposta"
}

# 1. Login
echo ""
echo "[1/3] Login do gerenciador"

request POST "/api/auth/login" "200" \
    -H "Content-Type: application/json" \
    -d "{\"email\":\"$EMAIL\",\"senha\":\"$SENHA\"}" \
    >/dev/null

echo "Login realizado."

# 2. Consultar submissões
echo ""
echo "[2/3] Consultar submissões do gerenciador"

SUBMISSOES=$(request GET "/api/gerenciador/submissoes" "200")

echo "$SUBMISSOES" | jq .

# 3. Exportar CSV
echo ""
echo "[3/3] Exportar relatório CSV"

CSV_STATUS=$(curl -sS \
    -b "$COOKIE_FILE" \
    -c "$COOKIE_FILE" \
    -o /dev/null \
    -w '%{http_code}' \
    "${BASE_URL}/api/gerenciador/submissoes/exportar-csv")

if [[ "$CSV_STATUS" != "200" ]]; then
    echo "ERRO: exportação CSV retornou HTTP $CSV_STATUS"
    exit 1
fi

echo "HTTP 200 - Exportação CSV realizada."

echo ""
echo "=========================================="
echo " ETAPAS INICIAIS CONCLUÍDAS"
echo "=========================================="

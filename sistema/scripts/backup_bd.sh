#!/usr/bin/env bash
set -euo pipefail

# Respaldo automatizado MySQL - Sistema de Ventas Charapita S.A.C. (RNF-02)
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-charapita_ventas_db}"
DB_USER="${DB_USER:-root}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKUP_DIR="${BACKUP_DIR:-$SCRIPT_DIR/../backups}"
RETENTION_DAYS="${RETENTION_DAYS:-30}"

mkdir -p "$BACKUP_DIR"

TS="$(date +%Y%m%d_%H%M%S)"
BACKUP_FILE="$BACKUP_DIR/${DB_NAME}_${TS}.sql"

if [ -n "${DB_PASSWORD:-}" ]; then
    export MYSQL_PWD="$DB_PASSWORD"
fi

if ! mysqldump --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" \
    --single-transaction --routines --triggers --events "$DB_NAME" > "$BACKUP_FILE"; then
    rm -f "$BACKUP_FILE"
    echo "[ERROR] Falló el respaldo de la base de datos $DB_NAME." >&2
    exit 1
fi

unset MYSQL_PWD

find "$BACKUP_DIR" -maxdepth 1 -type f -name "*.sql" -mtime "+$RETENTION_DAYS" -delete

echo "[OK] Respaldo generado exitosamente: $BACKUP_FILE"

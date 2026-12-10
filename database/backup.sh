#!/usr/bin/env bash
set -euo pipefail

# Sao lưu CSDL VolunteerHub bằng mysqldump (tương thích MySQL 8 và TiDB Cloud).
# Cách dùng:
#   DB_HOST=... DB_PORT=4000 DB_NAME=volunteerhub DB_USER=... DB_PASSWORD=... DB_USE_SSL=true ./database/backup.sh

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_DIR="${BACKUP_DIR:-$SCRIPT_DIR/backups}"
mkdir -p "$OUT_DIR"

HOST="${DB_HOST:-localhost}"
PORT="${DB_PORT:-3306}"
NAME="${DB_NAME:-volunteerhub}"
USER="${DB_USER:-root}"
PASS="${DB_PASSWORD:-}"
USE_SSL="${DB_USE_SSL:-false}"

TS="$(date -u +%Y%m%d-%H%M%S)"
OUT_FILE="$OUT_DIR/volunteerhub-$TS.sql"

SSL_ARGS=()
if [ "$USE_SSL" = "true" ]; then
  SSL_ARGS+=(--ssl-mode=REQUIRED)
fi

MYSQL_PWD="$PASS" mysqldump \
  -h "$HOST" \
  -P "$PORT" \
  -u "$USER" \
  "${SSL_ARGS[@]}" \
  --single-transaction \
  --set-gtid-purged=OFF \
  --default-character-set=utf8mb4 \
  "$NAME" > "$OUT_FILE"

if command -v gzip >/dev/null 2>&1; then
  gzip -f "$OUT_FILE"
  OUT_FILE="$OUT_FILE.gz"
fi

echo "Backup completed: $OUT_FILE"

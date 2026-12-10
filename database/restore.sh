#!/usr/bin/env bash
set -euo pipefail

# Phục hồi CSDL VolunteerHub từ file .sql hoặc .sql.gz
# Cách dùng:
#   DB_HOST=... DB_PORT=3306 DB_NAME=volunteerhub DB_USER=root DB_PASSWORD=... ./database/restore.sh database/backups/volunteerhub-....sql.gz

if [ $# -lt 1 ]; then
  echo "Usage: $0 <backup.sql|backup.sql.gz>" >&2
  exit 1
fi

BACKUP_FILE="$1"
if [ ! -f "$BACKUP_FILE" ]; then
  echo "File not found: $BACKUP_FILE" >&2
  exit 1
fi

HOST="${DB_HOST:-localhost}"
PORT="${DB_PORT:-3306}"
NAME="${DB_NAME:-volunteerhub}"
USER="${DB_USER:-root}"
PASS="${DB_PASSWORD:-}"
USE_SSL="${DB_USE_SSL:-false}"

SSL_ARGS=()
if [ "$USE_SSL" = "true" ]; then
  SSL_ARGS+=(--ssl-mode=REQUIRED)
fi

if [[ "$BACKUP_FILE" == *.gz ]]; then
  gunzip -c "$BACKUP_FILE" | MYSQL_PWD="$PASS" mysql -h "$HOST" -P "$PORT" -u "$USER" "${SSL_ARGS[@]}" --default-character-set=utf8mb4 "$NAME"
else
  MYSQL_PWD="$PASS" mysql -h "$HOST" -P "$PORT" -u "$USER" "${SSL_ARGS[@]}" --default-character-set=utf8mb4 "$NAME" < "$BACKUP_FILE"
fi

echo "Restore completed from: $BACKUP_FILE"

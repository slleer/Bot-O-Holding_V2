#!/usr/bin/env bash
set -euo pipefail

# Locate sqlcmd across mssql-tools18 (requires -C for self-signed TLS) and legacy mssql-tools
if [ -x /opt/mssql-tools18/bin/sqlcmd ]; then
  SQLCMD_ARGS=(/opt/mssql-tools18/bin/sqlcmd -C)
elif [ -x /opt/mssql-tools/bin/sqlcmd ]; then
  SQLCMD_ARGS=(/opt/mssql-tools/bin/sqlcmd)
else
  echo "ERROR: sqlcmd not found in container." >&2
  exit 1
fi

SERVER="${DB_HOST:-mssql},${DB_PORT:-1433}"
MAX_ATTEMPTS="${DB_INIT_MAX_ATTEMPTS:-30}"
SLEEP_SECONDS="${DB_INIT_RETRY_SECONDS:-2}"

LOGIN_USER=""
LOGIN_PASS=""

# Wait for SQL Server to accept connections (handles shared-infra server reboots
# where compose.prod.yaml cannot use depends_on across separate Compose files).
for attempt in $(seq 1 "$MAX_ATTEMPTS"); do
  if "${SQLCMD_ARGS[@]}" -S "$SERVER" -U "$DB_ADMIN_USER" -P "$DB_ADMIN_PASSWORD" -Q "SELECT 1" >/dev/null 2>&1; then
    echo "Authenticated with admin login [$DB_ADMIN_USER] on attempt $attempt."
    LOGIN_USER="$DB_ADMIN_USER"
    LOGIN_PASS="$DB_ADMIN_PASSWORD"
    break
  fi

  if [ -n "${MSSQL_SA_PASSWORD:-}" ] && \
     "${SQLCMD_ARGS[@]}" -S "$SERVER" -U "sa" -P "$MSSQL_SA_PASSWORD" -Q "SELECT 1" >/dev/null 2>&1; then
    echo "Admin login not ready yet; bootstrapping with [sa] on attempt $attempt..."
    LOGIN_USER="sa"
    LOGIN_PASS="$MSSQL_SA_PASSWORD"
    break
  fi

  echo "Waiting for SQL Server at $SERVER (attempt $attempt/$MAX_ATTEMPTS)..."
  sleep "$SLEEP_SECONDS"
done

if [ -z "$LOGIN_USER" ]; then
  echo "ERROR: Could not authenticate to SQL Server at $SERVER after $MAX_ATTEMPTS attempts." >&2
  exit 1
fi

"${SQLCMD_ARGS[@]}" -b -S "$SERVER" -U "$LOGIN_USER" -P "$LOGIN_PASS" -i /init/init.sql

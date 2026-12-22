#!/usr/bin/env bash
# Creates .env with random secrets and updates the existing database password.
set -euo pipefail
[ -f .env ] && { echo ".env already exists; nothing changed."; exit 0; }
db=$(openssl rand -hex 24)
jwt=$(openssl rand -hex 48)
docker exec banking-db psql -U postgres -c "ALTER USER postgres PASSWORD '$db';"
printf 'DB_PASSWORD=%s\nJWT_SECRET=%s\n' "$db" "$jwt" > .env
echo "Done. Keep .env private."

#!/usr/bin/env bash
# Run once, with banking-db up and the latest app already started.
# Saves the current table structure (no data) as the first Flyway migration.
set -euo pipefail
out=src/main/resources/db/migration/V1__baseline.sql
[ -f "$out" ] && { echo "$out already exists; nothing changed."; exit 0; }
mkdir -p "$(dirname "$out")"
# drop psql-only commands and the search_path line, which Flyway cannot use
docker exec banking-db pg_dump -U postgres -d banking_db --schema-only --no-owner --no-privileges \
  | grep -v -e '^\\' -e "set_config('search_path'" > "$out.tmp"
grep -q 'CREATE TABLE public.cards' "$out.tmp" || { rm "$out.tmp"; echo "Cards table missing: start the latest app first."; exit 1; }
mv "$out.tmp" "$out"
echo "Created $out"

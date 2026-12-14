#!/usr/bin/env bash
# Restaure la base de demonstration (4 bases PostgreSQL) dans le conteneur Docker.
set -euo pipefail
cd "$(dirname "$0")/.."
for db in authdb academicdb notesdb resultatsdb; do
  echo "Restauration de $db..."
  docker compose exec -T postgres psql -q -U notes -d "$db" < "deploy/demo-data/$db.sql"
done
echo "Termine. Redemarrez les services : docker compose restart auth-service academic-service notes-service resultats-service"

#!/usr/bin/env bash
# Lancement SANS Docker (profil H2 en memoire). Prerequis : JDK 21, Node.js 20+.
# Usage : ./scripts/run-local.sh [--postgres]      Arret : Ctrl+C
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PROFILE="--spring.profiles.active=h2"
[ "${1:-}" = "--postgres" ] && PROFILE=""
mkdir -p "$ROOT/logs"
cd "$ROOT/backend" && ./mvnw -q -B -DskipTests package
PIDS=()
trap 'kill "${PIDS[@]}" 2>/dev/null' EXIT
for s in discovery-server auth-service academic-service notes-service resultats-service api-gateway; do
  echo "Demarrage de $s (logs/$s.log)"
  java -jar "$s/target/app.jar" $PROFILE > "$ROOT/logs/$s.log" 2>&1 &
  PIDS+=($!)
  [ "$s" = discovery-server ] && sleep 15
done
cd "$ROOT/frontend"
[ -d node_modules ] || npm install
echo "Interface : http://localhost:5173   (Eureka : http://localhost:8761)"
npm run dev

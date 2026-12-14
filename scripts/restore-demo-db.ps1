# Restaure la base de demonstration (4 bases PostgreSQL) dans le conteneur Docker.
# Usage (PowerShell, depuis la racine du projet) : .\scripts\restore-demo-db.ps1
$ErrorActionPreference = "Stop"
foreach ($db in "authdb", "academicdb", "notesdb", "resultatsdb") {
    Write-Host "Restauration de $db..."
    Get-Content -Raw "deploy\demo-data\$db.sql" | docker compose exec -T postgres psql -q -U notes -d $db
}
Write-Host "Termine. Redemarrez les services : docker compose restart auth-service academic-service notes-service resultats-service"

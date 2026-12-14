# Lancement SANS Docker sous Windows (profil H2 en memoire : aucune base a installer).
# Prerequis : JDK 21 et Node.js 20+.  Usage : .\scripts\run-local.ps1
# Ajoutez -Postgres pour utiliser PostgreSQL (localhost:5434, voir docs/DEPLOIEMENT.md).
param([switch]$Postgres)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location "$root\backend"
Write-Host "Compilation des microservices..."
& .\mvnw.cmd -q -B -DskipTests package
if ($LASTEXITCODE -ne 0) { throw "Echec de la compilation Maven" }

$springArgs = if ($Postgres) { @() } else { @("--spring.profiles.active=h2") }
$services = "discovery-server", "auth-service", "academic-service", "notes-service", "resultats-service", "api-gateway"
foreach ($s in $services) {
    Write-Host "Demarrage de $s..."
    Start-Process -FilePath "java" -ArgumentList (@("-jar", "$s\target\app.jar") + $springArgs) -WindowStyle Minimized
    if ($s -eq "discovery-server") { Start-Sleep -Seconds 15 }
}
Set-Location "$root\frontend"
if (-not (Test-Path node_modules)) { npm install }
Write-Host "Interface : http://localhost:5173   (Eureka : http://localhost:8761)"
npm run dev

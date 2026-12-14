# Guide d'installation et de déploiement

Trois façons de lancer le projet, de la plus simple à la plus manuelle :

| Méthode | Prérequis | Base de données | Recommandé pour |
|---|---|---|---|
| **A. Docker Compose** | Docker Desktop (Windows) / Docker Engine (Linux) | PostgreSQL (conteneur) | Démonstration, soutenance, déploiement |
| **B. Scripts locaux** | JDK 21 + Node.js 20+ | H2 en mémoire (ou PostgreSQL) | Machine sans Docker |
| **C. IDE** | JDK 21 + Node.js 20+ + IntelliJ/VS Code | H2 ou PostgreSQL | Développement, débogage |

Ports utilisés : 3000 (interface Docker), 5173 (interface dev), 8080 (gateway), 8761 (Eureka), 8081–8084 (services, non exposés avec Docker), 5434 (PostgreSQL Docker).

---

## A. Docker Compose (recommandé)

### Windows 10/11

1. Installer **Docker Desktop** : https://www.docker.com/products/docker-desktop/ (moteur WSL 2, proposé par défaut). Le lancer et attendre « Engine running ».
2. Installer **Git** : https://git-scm.com/download/win et **Node.js LTS** : https://nodejs.org (uniquement pour le script de démonstration).
3. Dans **PowerShell** :

```powershell
git clone https://github.com/Hicham-in-tech/gestion-notes-salma.git
cd gestion-notes-salma
copy .env.example .env          # optionnel : changer JWT_SECRET / mots de passe
docker compose up -d --build    # 1er lancement : 5 à 10 min (téléchargements + compilation)
docker compose ps               # tous les services "Up"
```

4. Attendre ~1 minute que les services s'enregistrent dans Eureka (http://localhost:8761 doit lister 5 applications), puis ouvrir **http://localhost:3000**.
5. (Optionnel) Charger des notes et des résultats publiés de démonstration :

```powershell
node scripts\seed-demo.mjs
```

> Pour retrouver exactement la base des captures d'écran : `.\scripts\restore-demo-db.ps1`
> (si PowerShell refuse les scripts : `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`).

### Linux / macOS

```bash
git clone https://github.com/Hicham-in-tech/gestion-notes-salma.git && cd gestion-notes-salma
cp .env.example .env
docker compose up -d --build
node scripts/seed-demo.mjs          # ou ./scripts/restore-demo-db.sh
```

### Commandes utiles

```bash
docker compose logs -f notes-service      # suivre les logs d'un service
docker compose restart resultats-service  # redémarrer un service
docker compose up -d --build notes-service  # reconstruire après modification du code
docker compose down                       # arrêter (les données sont conservées)
docker compose down -v                    # arrêter ET effacer la base (repartir de zéro)
docker compose up -d --scale notes-service=2  # 2 instances : Eureka + LoadBalancer répartissent
```

---

## B. Sans Docker (scripts)

Prérequis : **JDK 21** (https://adoptium.net — cocher « Set JAVA_HOME ») et **Node.js 20+**. Maven n'est pas nécessaire (Maven Wrapper inclus).

**Windows (PowerShell)** :
```powershell
.\scripts\run-local.ps1            # profil H2 : rien d'autre à installer
.\scripts\run-local.ps1 -Postgres  # avec PostgreSQL (voir ci-dessous)
```
Chaque microservice démarre dans une fenêtre réduite ; l'interface s'ouvre sur **http://localhost:5173**. Pour tout arrêter : fermer les fenêtres `java` (ou `Get-Process java | Stop-Process`).

**Linux** :
```bash
./scripts/run-local.sh             # Ctrl+C arrête tout ; logs dans logs/
./scripts/run-local.sh --postgres
```

Puis, dans un autre terminal : `node scripts/seed-demo.mjs`.

> Avec le profil **H2**, les données sont en mémoire : elles sont réinitialisées (comptes, filières, matières, étudiants de démonstration) à chaque redémarrage.

### Utiliser un PostgreSQL local
Créer l'utilisateur et les 4 bases :
```sql
CREATE USER notes WITH PASSWORD 'notes';
CREATE DATABASE authdb OWNER notes;
CREATE DATABASE academicdb OWNER notes;
CREATE DATABASE notesdb OWNER notes;
CREATE DATABASE resultatsdb OWNER notes;
```
puis définir `DB_PORT=5432` (le défaut 5434 correspond au conteneur Docker), par exemple `$env:DB_PORT="5432"` en PowerShell. Le plus simple reste de lancer uniquement la base avec Docker : `docker compose up -d postgres`.

---

## C. Depuis un IDE

1. Ouvrir le dossier `backend/` comme projet Maven (IntelliJ : *Open* → `backend/pom.xml`).
2. Lancer dans l'ordre les classes `*Application` : `DiscoveryServerApplication`, puis `AuthServiceApplication`, `AcademicServiceApplication`, `NotesServiceApplication`, `ResultatsServiceApplication`, `ApiGatewayApplication`. Ajouter `--spring.profiles.active=h2` dans les arguments pour se passer de PostgreSQL.
3. Frontend : `cd frontend && npm install && npm run dev` (proxy `/api` → `http://localhost:8080`, modifiable via la variable `GATEWAY_URL`).

---

## Variables d'environnement

| Variable | Défaut | Service(s) | Rôle |
|---|---|---|---|
| `JWT_SECRET` | `change-me-dev-secret...` | auth, gateway | Clé de signature HS256 (≥ 32 caractères, **identique** sur les deux) |
| `JWT_TTL` | `28800` | auth | Durée de validité du jeton (secondes) |
| `DB_HOST` / `DB_PORT` | `localhost` / `5434` | services métier | Serveur PostgreSQL |
| `DB_NAME` | `authdb`, `academicdb`… | services métier | Base de chaque service |
| `DB_USER` / `DB_PASSWORD` | `notes` / `notes` | services métier, postgres | Identifiants |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | tous | Adresse d'Eureka |
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | gateway | Origines autorisées |
| `POIDS_CONTROLE` | `0.4` | notes | Poids du CC dans la note finale |
| `PORT` | 8080…8084, 8761 | tous | Port HTTP |

Règles de délibération : `app.resultats.*` dans `backend/resultats-service/src/main/resources/application.yml`.

## Mise en production — liste de contrôle

- [ ] `JWT_SECRET` long et aléatoire, `DB_PASSWORD` fort (fichier `.env` non versionné)
- [ ] Ne pas publier les ports 8761 et 5434 (retirer leurs lignes `ports:` du compose)
- [ ] HTTPS devant le frontend (reverse proxy : Caddy, Traefik ou nginx + Let's Encrypt)
- [ ] Changer ou supprimer les comptes de démonstration (`admin/admin123`…)
- [ ] Sauvegarde du volume `pgdata` (`docker compose exec postgres pg_dumpall -U notes > backup.sql`)
- [ ] Remplacer `ddl-auto: update` par des migrations Flyway

## Dépannage

| Symptôme | Solution |
|---|---|
| L'interface affiche « Service momentanément indisponible » ou 503 juste après le démarrage | Les services ne sont pas encore enregistrés dans Eureka : attendre ~1 min (vérifier http://localhost:8761) |
| `port is already allocated` | Un autre programme utilise 3000, 8080, 8761 ou 5434 : l'arrêter ou changer le port à gauche dans `docker-compose.yml` (ex. `"8081:8080"`) |
| `./mvnw: not found` ou `bad interpreter` dans le build Docker sous Windows | Fins de ligne CRLF : `git config --global core.autocrlf input` puis recloner (le Dockerfile corrige déjà ce cas) |
| `mvnw.cmd` : « JAVA_HOME not found » | Installer le JDK 21 et définir `JAVA_HOME` |
| Connexion refusée à PostgreSQL en mode local | Vérifier `DB_PORT` (5434 = conteneur Docker, 5432 = PostgreSQL installé) |
| Jeton invalide après changement de `JWT_SECRET` | Se reconnecter (les anciens jetons ne sont plus valides) |
| Repartir d'une base vide | `docker compose down -v && docker compose up -d` |
| `No space left on device` pendant le build | Libérer de l'espace Docker : `docker builder prune -a` et `docker image prune -a` |

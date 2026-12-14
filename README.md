# Gestion des notes et des résultats

Application web en **microservices Spring Boot** pour gérer le cycle complet de l'évaluation dans une faculté. Elle permet de :
- **gérer les matières** ;
- **saisir et modifier les notes** ;
- **calculer les moyennes** ;
- **consulter et publier les résultats**.

Projet d'Architecture logicielle (SITCN2, ENSA Agadir), sujet n° 6. Équipe : Loulida, Dounia.

![Espace étudiant](docs/screenshots/12-etudiant-accueil.png)

| | |
|---|---|
| **Backend** | Java 21 · Spring Boot 4.1 · Spring Cloud 2025.1 (Gateway, Eureka, LoadBalancer) · Spring Data JPA / Hibernate 7 |
| **Base de données** | PostgreSQL 16, une base par microservice (H2 en option) |
| **Frontend** | React 19 · TypeScript · Vite |
| **Sécurité** | JWT HS256 vérifié au gateway · BCrypt · contrôle d'accès par rôle |
| **Déploiement** | Docker Compose (Windows, Linux, macOS) ou scripts PowerShell / Bash |
| **Tests** | JUnit 5 · collection Postman (48 requêtes, 57 assertions, toutes au vert) |

---

## Démarrage rapide

Prérequis : **Docker Desktop** (Windows/macOS) ou Docker Engine (Linux). Node.js est seulement nécessaire pour charger les données de démonstration.

```bash
git clone https://github.com/Hicham-in-tech/gestion-notes-salma.git
cd gestion-notes-salma
docker compose up -d --build        # premier lancement : 5 à 10 minutes
node scripts/seed-demo.mjs          # notes, calcul et publication de démonstration
```

Après environ 1 minute (le temps que les services s'enregistrent dans Eureka) :

| URL | |
|---|---|
| **http://localhost:3000** | Application |
| http://localhost:8761 | Tableau de bord Eureka (5 services enregistrés) |
| http://localhost:8080 | API Gateway, pour Postman |

Sans Docker : `.\scripts\run-local.ps1` (Windows) ou `./scripts/run-local.sh` (Linux). Il faut seulement un JDK 21 et Node.js ; la base H2 est en mémoire. Le guide complet est dans **[docs/DEPLOIEMENT.md](docs/DEPLOIEMENT.md)**.

### Comptes de démonstration

| Rôle | Identifiant | Mot de passe | Ce qu'il peut faire |
|---|---|---|---|
| Administratrice | `admin` | `admin123` | Tout : référentiel, comptes, notes, calcul et publication |
| Enseignant | `prof.alami` | `prof123` | Saisir les notes de GEMD101, GEMD102 et GEMD201 |
| Enseignante | `prof.bennani` | `prof123` | Saisir les notes de GEMD103, GEMD104 et GFC101 |
| Étudiante | `jamila.alahian` | `etudiant123` | Consulter son dossier et ses résultats publiés |
| Étudiant | `omar.idrissi` | `etudiant123` | Idem |

### Données de test

- **Au premier démarrage**, chaque service remplit sa base si elle est vide :
  - 2 filières : GEMD (Gestion Ebusiness et Marketing Digital) et GFC ;
  - 8 matières avec coefficients et enseignants ;
  - 8 étudiants ;
  - 5 comptes.
- **`node scripts/seed-demo.mjs`** :
  - saisit 30 notes réalistes (GEMD, S1, année en cours) ;
  - trace 2 corrections avec motif ;
  - calcule puis publie les résultats.
- **`deploy/demo-data/*.sql`** est l'export réel des 4 bases utilisées pour les captures. Pour le restaurer : `scripts/restore-demo-db.ps1` ou `.sh`.

Résultats obtenus avec ces données (GEMD S1) :

| Rang | Étudiant | Moyenne | Décision |
|---|---|---|---|
| 1 | LOULIDA Yasmine | 17,05 | Admis, Très bien |
| 2 | ALAHIAN Jamila | 14,86 | Admis, Bien |
| 3 | EL AMRANI Salma | 13,63 | Admis, Assez bien |
| 4 | IDRISSI Omar | 10,66 | Admis, Passable (une matière compensée) |
| 5 | BOUDOUCH Hicham | 10,25 | Rattrapage : une note éliminatoire (4,10 < 5) |
| 6 | OUAZZANI Karim | 6,43 | Ajourné |

---

## Architecture

```mermaid
flowchart LR
    U[React :3000] --> G[API Gateway :8080<br/>JWT · CORS · routage]
    G --> A[auth-service]
    G --> C[academic-service]
    G --> N[notes-service]
    G --> R[resultats-service]
    C -- REST --> A
    C -- REST --> N
    N -- REST --> C
    R -- REST --> C
    R -- REST --> N
    A & C & N & R & G -. Eureka .-> E[(discovery-server :8761)]
    A --- DA[(authdb)]
    C --- DC[(academicdb)]
    N --- DN[(notesdb)]
    R --- DR[(resultatsdb)]
```

| Microservice | Responsabilité |
|---|---|
| `discovery-server` | Annuaire Eureka |
| `api-gateway` | Point d'entrée unique. Vérifie le JWT, supprime les en-têtes d'identité envoyés par le client, route vers les services via `lb://` |
| `auth-service` | Comptes, rôles (ADMIN, ENSEIGNANT, ETUDIANT), mots de passe BCrypt, émission des JWT |
| `academic-service` | Filières, **matières** (coefficient, semestre, enseignant responsable) et étudiants. Crée le compte d'un nouvel étudiant via auth-service |
| `notes-service` | **Saisie** unitaire ou groupée, **modification** avec motif et historique, note finale, statistiques par matière, verrouillage |
| `resultats-service` | **Moyennes** semestrielles pondérées, décision, mention, rang, **publication** et dépublication, consultation |

Règles métier :
- Note d'une matière : `finale = max(CC × 0,4 + Examen × 0,6 ; Rattrapage)`.
- Moyenne du semestre : moyenne des notes pondérée par les coefficients.
- Décision :
  - **Admis** si la moyenne est ≥ 10 et qu'aucune note n'est < 5 ;
  - **Ajourné** si la moyenne est < 7 ;
  - **Rattrapage** sinon ;
  - **Incomplet** s'il manque une note.
- Une fois les résultats publiés, les notes de la session sont **verrouillées**.

---

## Captures d'écran

<table>
<tr><td width="50%"><b>Connexion</b><br><img src="docs/screenshots/01-login.png"></td>
<td width="50%"><b>Accueil de l'administration</b><br><img src="docs/screenshots/02-admin-accueil.png"></td></tr>
<tr><td><b>Gérer les matières</b><br><img src="docs/screenshots/03-admin-matieres.png"></td>
<td><b>Saisie des notes : note finale en direct, verrouillage après publication</b><br><img src="docs/screenshots/04-saisie-notes.png"></td></tr>
<tr><td><b>Historique des modifications d'une note</b><br><img src="docs/screenshots/05-saisie-notes-historique.png"></td>
<td><b>Résultats : statistiques, décisions, publication</b><br><img src="docs/screenshots/06-resultats-publication.png"></td></tr>
<tr><td><b>Détail d'un résultat par matière</b><br><img src="docs/screenshots/07-resultat-detail.png"></td>
<td><b>Étudiants</b><br><img src="docs/screenshots/08-admin-etudiants.png"></td></tr>
<tr><td><b>Utilisateurs et rôles</b><br><img src="docs/screenshots/09-admin-utilisateurs.png"></td>
<td><b>Espace enseignant</b><br><img src="docs/screenshots/10-enseignant-accueil.png"></td></tr>
<tr><td><b>Saisie limitée aux matières de l'enseignant</b><br><img src="docs/screenshots/11-enseignant-saisie.png"></td>
<td><b>Résultats publiés côté étudiant</b><br><img src="docs/screenshots/13-etudiant-resultats.png"></td></tr>
</table>

---

## Tests

```bash
cd backend && ./mvnw test                                        # tests unitaires (Windows : mvnw.cmd test)
npx newman run postman/gestion-notes.postman_collection.json     # 48 requêtes sur la pile lancée
```

Il est aussi possible d'importer `postman/gestion-notes.postman_collection.json` dans Postman puis de lancer le dossier avec le *Runner*.

La collection couvre :
- l'authentification ;
- les rôles (401 et 403) ;
- la validation (400) ;
- les appels entre services (création d'un compte étudiant, vérification des inscrits) ;
- le calcul des moyennes ;
- la publication et le verrouillage (409) ;
- l'intégrité entre bases (suppression refusée tant que des notes existent).

---

## Structure du dépôt

```
├── backend/                  Maven multi-modules + Maven Wrapper (mvnw, mvnw.cmd)
│   ├── discovery-server/     Eureka
│   ├── api-gateway/          Spring Cloud Gateway + filtre JWT
│   ├── auth-service/
│   ├── academic-service/
│   ├── notes-service/
│   ├── resultats-service/
│   └── Dockerfile            image générique (--build-arg MODULE=...)
├── frontend/                 React + Vite (+ Dockerfile nginx)
├── deploy/
│   ├── init-databases.sql    création des 4 bases
│   └── demo-data/            export SQL de la base de démonstration
├── docs/
│   ├── RAPPORT.md            rapport technique complet (UML, choix, difficultés)
│   ├── API.md                documentation des endpoints REST
│   ├── DEPLOIEMENT.md        installation Windows / Linux, configuration, dépannage
│   ├── uml/                  sources PlantUML
│   └── screenshots/
├── postman/                  collection et environnement Postman
├── scripts/                  seed-demo.mjs, run-local.ps1/.sh, restore-demo-db.ps1/.sh
├── docker-compose.yml
└── .env.example
```

## Documentation

- **[Rapport technique](docs/RAPPORT.md)** :
  - analyse et cas d'utilisation ;
  - diagrammes de classes, de séquence, d'états et de déploiement ;
  - architecture, sécurité, choix techniques, tests ;
  - difficultés rencontrées et perspectives.
- **[Documentation des API REST](docs/API.md)**
- **[Guide de déploiement](docs/DEPLOIEMENT.md)**

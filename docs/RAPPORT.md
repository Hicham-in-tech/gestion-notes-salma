# Rapport technique — Gestion des notes et des résultats

**Projet :** Architecture logicielle — SITCN2, ENSA Agadir
**Sujet n° 6 :** Gestion des notes et des résultats — *gérer les matières ; saisir et modifier les notes ; calculer les moyennes ; consulter et publier les résultats.*
**Équipe :** Loulida · Dounia
**Architecture :** microservices Spring Boot, API REST, API Gateway, découverte de services (Eureka), Spring Data JPA / Hibernate, PostgreSQL, interface React.

---

## Sommaire

1. [Analyse du sujet et besoins](#1-analyse-du-sujet-et-besoins)
2. [Acteurs et cas d'utilisation](#2-acteurs-et-cas-dutilisation)
3. [Entités métier et modèle de données](#3-entités-métier-et-modèle-de-données)
4. [Architecture adoptée](#4-architecture-adoptée)
5. [Décomposition en microservices](#5-décomposition-en-microservices)
6. [Communication entre microservices](#6-communication-entre-microservices)
7. [Diagrammes de séquence](#7-diagrammes-de-séquence)
8. [Sécurité](#8-sécurité)
9. [Règles métier implémentées](#9-règles-métier-implémentées)
10. [Interface utilisateur](#10-interface-utilisateur)
11. [Choix techniques](#11-choix-techniques)
12. [Tests](#12-tests)
13. [Déploiement](#13-déploiement)
14. [Difficultés rencontrées et solutions](#14-difficultés-rencontrées-et-solutions)
15. [Limites et perspectives](#15-limites-et-perspectives)

Documents liés : [API.md](API.md) (endpoints) · [DEPLOIEMENT.md](DEPLOIEMENT.md) (installation Windows/Linux) · [uml/](uml/) (sources PlantUML) · [../postman/](../postman/) (collection de tests).

---

## 1. Analyse du sujet et besoins

### 1.1 Contexte
Une faculté (ici la FEG de Taroudant, filière « Gestion Ebusiness et Marketing Digital ») doit gérer le cycle complet de l'évaluation : définir les matières de chaque semestre et leur coefficient, faire saisir les notes par les enseignants responsables, calculer les moyennes, délibérer (admis / rattrapage / ajourné), puis publier les résultats aux étudiants — sans qu'une note puisse être modifiée en douce après publication.

### 1.2 Besoins fonctionnels

| # | Besoin | Couverture |
|---|---|---|
| BF1 | Authentification et gestion des utilisateurs (3 rôles) | auth-service |
| BF2 | Gérer les filières et les étudiants (CRUD, recherche) | academic-service |
| BF3 | **Gérer les matières** : CRUD, coefficient, semestre, enseignant responsable | academic-service |
| BF4 | **Saisir les notes** (CC, examen, rattrapage), unitaire ou par matière entière | notes-service |
| BF5 | **Modifier les notes** avec motif obligatoire et historique | notes-service |
| BF6 | **Calculer les moyennes** : note finale par matière, statistiques par matière, moyenne pondérée par semestre | notes-service, resultats-service |
| BF7 | Délibérer : décision, mention, rang | resultats-service |
| BF8 | **Publier les résultats** (et dépublier) ; verrouiller les notes publiées | resultats-service + notes-service |
| BF9 | **Consulter les résultats** : administration (tous, avec statistiques), étudiant (les siens, publiés uniquement) | resultats-service |

### 1.3 Besoins non fonctionnels
- **Architecture microservices** : services indépendants, base de données par service, communication REST/JSON.
- **Point d'entrée unique** (API Gateway) et **découverte de services** (Eureka).
- **Sécurité** : authentification JWT, contrôle d'accès par rôle, mots de passe hachés (BCrypt).
- **Traçabilité** : historique de chaque modification de note (avant / après / motif / auteur / date).
- **Intégrité** : impossible de supprimer une matière ou un étudiant qui a des notes ; impossible de modifier une note après publication.
- **Portabilité** : exécution identique sous Windows et Linux (Docker Compose, scripts PowerShell et Bash, Maven Wrapper).

## 2. Acteurs et cas d'utilisation

| Acteur | Description |
|---|---|
| **Administrateur** (scolarité) | Gère le référentiel (filières, matières, étudiants, comptes), peut saisir toutes les notes, calcule, publie et dépublie les résultats |
| **Enseignant** | Saisit et modifie les notes **de ses matières uniquement**, consulte les statistiques et les résultats |
| **Étudiant** | Consulte son dossier et ses résultats **publiés** |

```mermaid
flowchart LR
    A((Administrateur))
    E((Enseignant))
    S((Étudiant))
    subgraph Système de gestion des notes
        UC0([S'authentifier])
        UC1([Gérer les utilisateurs])
        UC2([Gérer les filières])
        UC3([Gérer les matières])
        UC4([Gérer les étudiants])
        UC5([Saisir les notes])
        UC6([Modifier une note avec motif])
        UC7([Consulter l'historique d'une note])
        UC8([Consulter les statistiques d'une matière])
        UC9([Calculer les résultats / moyennes])
        UC10([Publier / dépublier les résultats])
        UC11([Consulter les résultats de la promotion])
        UC12([Consulter ses résultats publiés])
    end
    A --- UC0 & UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7 & UC8 & UC9 & UC10 & UC11
    E --- UC0 & UC5 & UC6 & UC7 & UC8 & UC11
    S --- UC0 & UC12
    UC6 -. include .-> UC7
    UC10 -. include .-> UC9
```

## 3. Entités métier et modèle de données

Chaque microservice possède **sa propre base** (pattern *Database per Service*) : il n'y a donc **pas de clé étrangère entre services** ; les références inter-services sont des identifiants (`etudiantId`, `matiereId`…) dont la cohérence est garantie par des appels REST.

### 3.1 Diagramme de classes (domaine)

```mermaid
classDiagram
    direction LR
    namespace auth_service {
        class AppUser {
            Long id
            String username
            String email
            String nomComplet
            String passwordHash
            Role role
            Long etudiantId
            boolean actif
            Instant createdAt
        }
        class Role {
            <<enumeration>>
            ADMIN
            ENSEIGNANT
            ETUDIANT
        }
    }
    namespace academic_service {
        class Filiere {
            Long id
            String code
            String nom
            String departement
        }
        class Matiere {
            Long id
            String code
            String intitule
            double coefficient
            String semestre
            Long enseignantId
            String enseignantNom
        }
        class Etudiant {
            Long id
            String cne
            String nom
            String prenom
            String email
            LocalDate dateNaissance
            String promotion
            Long userId
        }
    }
    namespace notes_service {
        class Note {
            Long id
            Long etudiantId
            Long matiereId
            Long filiereId
            String semestre
            String anneeUniversitaire
            Double noteControle
            Double noteExamen
            Double noteRattrapage
            Double noteFinale
            boolean verrouille
            String saisiePar
        }
        class NoteHistorique {
            Long id
            Long noteId
            String anciennesValeurs
            String nouvellesValeurs
            String motif
            String modifiePar
            Instant dateModification
        }
    }
    namespace resultats_service {
        class Resultat {
            Long id
            Long etudiantId
            String cne
            String etudiantNom
            Long filiereId
            String semestre
            String anneeUniversitaire
            Double moyenne
            String mention
            Decision decision
            Integer rang
            boolean complet
            Statut statut
            Instant datePublication
        }
        class ResultatLigne {
            Long id
            Long matiereId
            String matiereCode
            String intitule
            double coefficient
            Double noteFinale
            String statut
        }
        class Decision {
            <<enumeration>>
            ADMIS
            RATTRAPAGE
            AJOURNE
            INCOMPLET
        }
        class Statut {
            <<enumeration>>
            BROUILLON
            PUBLIE
        }
    }
    AppUser --> Role
    Filiere "1" <-- "*" Matiere : filiere
    Filiere "1" <-- "*" Etudiant : filiere
    Note "1" <.. "*" NoteHistorique : noteId
    Resultat "1" *-- "*" ResultatLigne : lignes
    Resultat --> Decision
    Resultat --> Statut
    Etudiant ..> AppUser : userId (REST)
    Matiere ..> AppUser : enseignantId (REST)
    Note ..> Etudiant : etudiantId (REST)
    Note ..> Matiere : matiereId (REST)
    Resultat ..> Etudiant : etudiantId (REST)
```

Flèches pleines : relations JPA dans une même base. Pointillés : références par identifiant vers un autre microservice.

### 3.2 Bases de données et contraintes

| Base | Tables | Contraintes principales |
|---|---|---|
| `authdb` | `users` | `username` et `email` uniques |
| `academicdb` | `filiere`, `matiere`, `etudiant` | codes uniques, `cne` unique, FK `filiere_id` |
| `notesdb` | `note`, `note_historique` | unique (`etudiant_id`, `matiere_id`, `annee_universitaire`), index (`filiere_id`, `semestre`, `annee`) |
| `resultatsdb` | `resultat`, `resultat_ligne` | unique (`etudiant_id`, `semestre`, `annee_universitaire`), FK `resultat_id` |

`filiereId` et `semestre` sont **dénormalisés** dans `note` : resultats-service peut ainsi récupérer toutes les notes d'une session en un seul appel, sans interroger academic-service pour chaque note.

Les tables sont générées par Hibernate (`ddl-auto: update`). Un export réel des 4 bases avec les données de démonstration est fourni dans [`deploy/demo-data/`](../deploy/demo-data/).

## 4. Architecture adoptée

```mermaid
flowchart TB
    U[Navigateur<br/>React + Vite] -->|HTTP :3000| N[Nginx<br/>fichiers statiques + proxy /api]
    N -->|/api/**| G
    subgraph Docker["Réseau Docker"]
        G[API Gateway<br/>Spring Cloud Gateway :8080<br/>JWT + CORS + routage]
        D[(Eureka<br/>discovery-server :8761)]
        A[auth-service :8081]
        C[academic-service :8082]
        T[notes-service :8083]
        R[resultats-service :8084]
        P[(PostgreSQL 16<br/>authdb · academicdb<br/>notesdb · resultatsdb)]
        G -->|lb://auth-service| A
        G -->|lb://academic-service| C
        G -->|lb://notes-service| T
        G -->|lb://resultats-service| R
        C -->|REST| A
        C -->|REST| T
        T -->|REST| C
        R -->|REST| C
        R -->|REST| T
        A & C & T & R & G -.enregistrement / découverte.-> D
        A --- P
        C --- P
        T --- P
        R --- P
    end
```

**Principes :**
- **API Gateway** = point d'entrée unique : routage par préfixe d'URL vers les services résolus dans Eureka (`lb://`), vérification centralisée du JWT, CORS.
- **Eureka** = annuaire : chaque service s'enregistre au démarrage ; le gateway et les clients REST résolvent les noms logiques (`http://notes-service`) en adresses réelles, avec répartition de charge côté client (Spring Cloud LoadBalancer). On peut lancer plusieurs instances d'un service sans rien changer.
- **Une base par service** : aucun service ne lit la base d'un autre ; tout passe par les API.
- **Seuls le gateway, Eureka (supervision) et le frontend sont exposés** sur la machine hôte ; les microservices ne sont joignables que sur le réseau Docker interne.

### 4.1 Diagramme de déploiement

```mermaid
flowchart LR
    subgraph Poste["Poste client"]
        B[Navigateur web]
    end
    subgraph Hote["Serveur / PC — Docker Engine (Linux) ou Docker Desktop (Windows)"]
        F["frontend<br/>nginx:1.27 · port 3000"]
        GW["api-gateway<br/>temurin:21-jre · port 8080"]
        EU["discovery-server<br/>port 8761"]
        S1["auth-service"]
        S2["academic-service"]
        S3["notes-service"]
        S4["resultats-service"]
        PG[("postgres:16-alpine<br/>volume pgdata · port 5434")]
    end
    B --> F --> GW
    GW --> S1 & S2 & S3 & S4
    S1 & S2 & S3 & S4 --> PG
```

## 5. Décomposition en microservices

| Service | Responsabilité (contexte métier) | Base | Dépend de |
|---|---|---|---|
| **discovery-server** | Annuaire Eureka | — | — |
| **api-gateway** | Point d'entrée, routage, sécurité JWT, CORS | — | Eureka |
| **auth-service** | Comptes, rôles, mots de passe BCrypt, émission JWT | authdb | — |
| **academic-service** | Référentiel pédagogique : filières, **matières**, étudiants | academicdb | auth (création de compte), notes (intégrité) |
| **notes-service** | **Saisie/modification des notes**, note finale, historique, statistiques par matière, verrouillage | notesdb | academic (matière, enseignant, inscrits) |
| **resultats-service** | **Moyennes semestrielles**, délibération, rang, **publication**, consultation | resultatsdb | academic, notes |

Le découpage suit les **sous-domaines métier** du sujet : le référentiel (ce qui est enseigné, à qui), l'évaluation (les notes, qui changent souvent et doivent être tracées) et la délibération (un calcul global, versionné par statut brouillon/publié). Chaque service peut évoluer et être redéployé seul.

Structure interne identique pour chaque service métier :

```
ma.ensa.notes.<service>
├── <Service>Application.java    point d'entrée Spring Boot
├── DataSeeder.java               données initiales (base vide)
├── domain/                       entités JPA, repositories Spring Data, règles métier pures
├── api/                          contrôleurs REST, DTO (records), services transactionnels
├── client/                       clients REST vers les autres microservices
└── web/                          CurrentUser (identité), ApiException, gestion d'erreurs, RestClient
```

## 6. Communication entre microservices

Les appels internes utilisent **`RestClient` (Spring 6) annoté `@LoadBalanced`** : l'URL `http://notes-service/...` est résolue via Eureka. Un intercepteur **propage l'identité** de l'utilisateur (en-têtes `X-User-*`), si bien que les contrôles d'autorisation s'appliquent aussi aux appels en cascade.

| Appelant → Appelé | Endpoint | Pourquoi |
|---|---|---|
| academic → auth | `POST /api/users` | Créer le compte d'un nouvel étudiant |
| academic → auth | `DELETE /api/users/{id}` | Supprimer le compte d'un étudiant supprimé |
| academic → notes | `GET /api/notes/count` | Refuser la suppression d'une matière/étudiant qui a des notes |
| notes → academic | `GET /api/matieres/{id}` | Vérifier la matière et l'enseignant responsable |
| notes → academic | `GET /api/etudiants?filiereId=` | Vérifier que les étudiants sont inscrits dans la filière |
| resultats → academic | `GET /api/filieres/{id}`, `/api/matieres`, `/api/etudiants` | Données du calcul |
| resultats → notes | `GET /api/notes?filiereId&semestre&annee` | Notes finales de la session (un seul appel) |
| resultats → notes | `POST /api/notes/verrouillage` | Verrouiller / déverrouiller à la (dé)publication |

Les erreurs distantes sont traduites de façon homogène : une erreur 4xx du service appelé est renvoyée telle quelle, une indisponibilité donne 502/503 (voir `GlobalExceptionHandler`).

## 7. Diagrammes de séquence

### 7.1 Authentification et appel sécurisé

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant F as Frontend
    participant G as API Gateway
    participant E as Eureka
    participant A as auth-service
    participant C as academic-service
    U->>F: identifiant + mot de passe
    F->>G: POST /api/auth/login
    G->>E: résoudre auth-service
    G->>A: POST /api/auth/login
    A->>A: BCrypt.matches()
    A-->>G: 200 { token JWT HS256, user }
    G-->>F: 200
    F->>F: stocke le jeton
    F->>G: GET /api/matieres (Authorization: Bearer)
    G->>G: vérifie signature + expiration<br/>supprime X-User-* du client<br/>ajoute X-User-Id/Role
    G->>C: GET /api/matieres + X-User-*
    C-->>F: 200 [ ... ]
```

### 7.2 Saisie groupée des notes par un enseignant

```mermaid
sequenceDiagram
    actor P as Enseignant
    participant G as API Gateway
    participant N as notes-service
    participant C as academic-service
    participant DB as notesdb
    P->>G: POST /api/notes/saisie-groupee
    G->>N: + X-User-Role=ENSEIGNANT, X-User-Id=2
    N->>C: GET /api/matieres/1
    C-->>N: matière (enseignantId=2, filiereId=1)
    alt enseignantId ≠ utilisateur
        N-->>P: 403 Forbidden
    end
    N->>C: GET /api/etudiants?filiereId=1
    C-->>N: inscrits
    N->>DB: notes existantes (matière, année)
    loop chaque ligne
        alt nouvelle note
            N->>N: calcul note finale
            N->>DB: INSERT note
        else note modifiée
            N->>N: vérifie non verrouillée
            N->>DB: UPDATE note + INSERT historique
        end
    end
    N-->>P: 200 { crees, modifies, ignores }
```

### 7.3 Calcul et publication des résultats

```mermaid
sequenceDiagram
    actor A as Administrateur
    participant R as resultats-service
    participant C as academic-service
    participant N as notes-service
    A->>R: POST /api/resultats/calculer {filière, S1, 2026/2027}
    R->>R: refuse si déjà publiés (409)
    R->>C: GET filière, matières S1, étudiants
    R->>N: GET /api/notes?filiereId&semestre&annee
    R->>R: moyennes pondérées, décisions,<br/>mentions, rangs (Deliberation)
    R-->>A: 200 « 6 résultat(s) calculé(s) » (BROUILLON)
    A->>R: POST /api/resultats/publier
    R->>R: refuse si incomplets sans force
    R->>N: POST /api/notes/verrouillage (true)
    N-->>R: { notesConcernees: 30 }
    R->>R: statut = PUBLIE, datePublication
    R-->>A: 200 « 6 résultat(s) publié(s) »
    Note over A,N: Toute modification de note de la session renvoie alors 409
```

## 8. Sécurité

| Mesure | Mise en œuvre |
|---|---|
| Mots de passe | BCrypt (`spring-security-crypto`), jamais renvoyés par l'API |
| Jetons | JWT HS256 signé avec `JWT_SECRET` (≥ 32 caractères, refusé sinon), durée 8 h (`JWT_TTL`), vérification en temps constant (`MessageDigest.isEqual`), algorithme imposé (`alg=HS256`) |
| Vérification centralisée | `AuthenticationFilter` (GlobalFilter du gateway) : 401 si jeton absent/invalide/expiré |
| Usurpation d'identité | Le gateway **supprime** les en-têtes `X-User-*` reçus du client avant d'injecter l'identité vérifiée |
| Autorisations | Contrôle par rôle dans chaque service (`CurrentUser.require(...)`) + contrôles de propriété : enseignant ↔ matière, étudiant ↔ son dossier, étudiant ↔ résultats publiés |
| Isolation réseau | Les microservices ne publient aucun port : seul le gateway est accessible |
| Validation | Bean Validation sur tous les DTO (bornes 0–20, formats `S1`…`S6`, `2026/2027`…) |
| Erreurs | Messages génériques pour les erreurs internes (pas de trace Java renvoyée au client) |
| CORS | Origines autorisées configurables (`CORS_ORIGINS`) ; en production le frontend est servi sur la même origine (proxy nginx) |
| Conteneurs | Image JRE minimale, exécution sous un utilisateur non root |

Choix assumé : les services font confiance aux en-têtes du gateway (modèle « périmètre »). C'est sûr tant que les services ne sont pas exposés directement — ce que garantit le `docker-compose.yml`. Une évolution possible est la validation du JWT dans chaque service (défense en profondeur) ou un maillage mTLS.

## 9. Règles métier implémentées

**Note finale d'une matière** (`NoteCalculator`, notes-service) :
`normale = CC × 0,4 + Examen × 0,6` (Examen seul si pas de CC) ; `finale = max(normale, Rattrapage)`.

**Délibération du semestre** (`Deliberation`, resultats-service) :

| Condition | Décision |
|---|---|
| Une matière sans note finale | INCOMPLET (pas de moyenne ni de rang) |
| Moyenne ≥ 10 **et** aucune note < 5 | ADMIS (+ mention) |
| Moyenne < 7 | AJOURNÉ |
| Autres cas | RATTRAPAGE |

Mentions : Très bien ≥ 16, Bien ≥ 14, Assez bien ≥ 12, Passable ≥ 10. Matière VALIDÉE (≥ 10) ou COMPENSÉE (< 10 dans un semestre admis). Rang par moyenne décroissante, ex æquo au même rang.

**Cycle de vie des résultats :**

```mermaid
stateDiagram-v2
    [*] --> Brouillon : calculer
    Brouillon --> Brouillon : recalculer (notes corrigées)
    Brouillon --> Publie : publier (notes verrouillées)
    Publie --> Brouillon : dépublier (notes déverrouillées)
    Brouillon --> [*] : supprimer
```

Exemple réel (données de démonstration, GEMD S1 2026/2027) :

| Rang | Étudiant | Moyenne | Décision | Explication |
|---|---|---|---|---|
| 1 | LOULIDA Yasmine | 17,05 | Admis — Très bien | |
| 2 | ALAHIAN Jamila | 14,86 | Admis — Bien | |
| 3 | EL AMRANI Salma | 13,63 | Admis — Assez bien | |
| 4 | IDRISSI Omar | 10,66 | Admis — Passable | 8,90 en statistiques, compensée |
| 5 | BOUDOUCH Hicham | 10,25 | Rattrapage | moyenne ≥ 10 mais 4,10 < 5 (éliminatoire) |
| 6 | OUAZZANI Karim | 6,43 | Ajourné | moyenne < 7 |

## 10. Interface utilisateur

Application monopage **React 19 + TypeScript + Vite**, routage par rôle, inspirée de l'espace étudiant de la faculté : barre latérale noire avec élément actif violet, titres en *Inter Tight*, cartes blanches arrondies, carte « parcours » violette, carte sombre avec jauge de moyenne, carte lavande d'appel à l'action.

| Rôle | Écrans |
|---|---|
| Administrateur | Accueil (indicateurs), Filières, Matières (+ statistiques), Étudiants, Saisie des notes, Résultats (calcul, statistiques, publication), Utilisateurs |
| Enseignant | Accueil, Mes matières, Saisie des notes (ses matières), Résultats |
| Étudiant | Accueil (jauge de la dernière moyenne publiée), Mon profil, Mes résultats (détail par matière) |

Points d'ergonomie : grille de saisie type tableur avec aperçu immédiat de la note finale, cellules modifiées surlignées, valeurs invalides en rouge, motif demandé seulement si des notes existantes changent, bandeau de verrouillage après publication, historique par note, confirmations avant les opérations sensibles, mise en page responsive (mobile).

Captures : voir le [README](../README.md#captures-décran) et [`docs/screenshots/`](screenshots/).

## 11. Choix techniques

| Élément | Choix | Justification |
|---|---|---|
| Langage / runtime | Java 21 (LTS) | Records, pattern matching ; version LTS |
| Framework | Spring Boot 4.1.3 | Imposé par le sujet ; version actuelle |
| Microservices | Spring Cloud 2025.1.5 (Gateway WebFlux, Netflix Eureka, LoadBalancer) | Couple Boot/Cloud officiellement compatible |
| Persistance | Spring Data JPA + Hibernate 7 | Imposé ; requêtes JPQL dérivées et `@Query` |
| SGBD | PostgreSQL 16 (H2 en option) | SGBD relationnel robuste ; H2 pour lancer sans installation |
| Client inter-services | `RestClient` + `@LoadBalanced` | API synchrone moderne de Spring, résolution Eureka |
| Sécurité | JWT HS256 (implémentation JDK), BCrypt | Pas de dépendance supplémentaire, contrôle total, jeton vérifiable par le gateway réactif |
| DTO | `record` Java + Bean Validation | Immuables, concis, validés |
| Build | Maven multi-modules + Maven Wrapper (`mvnw` / `mvnw.cmd`) | Aucun Maven à installer, Windows et Linux |
| Frontend | React 19, TypeScript, Vite, React Router, lucide-react | Rapide, typé ; proxy de dev vers le gateway |
| Conteneurs | Docker multi-stage, Docker Compose | Déploiement en une commande ; étape de build commune mise en cache |
| Tests | JUnit 5, Postman/Newman | Règles métier unitaires + scénarios d'API bout en bout |

**Pourquoi pas de module « commun » partagé ?** Les quelques classes transverses (`CurrentUser`, `ApiException`, gestion d'erreurs) sont dupliquées dans chaque service : c'est volontaire, pour éviter un couplage de build et de version entre microservices (chaque service reste déployable seul).

## 12. Tests

### 12.1 Tests unitaires (JUnit 5)
- `NoteCalculatorTest` : pondération CC/examen, examen seul, rattrapage retenu au maximum, pas de note finale sans examen.
- `DeliberationTest` : moyenne pondérée et mention, note éliminatoire → rattrapage, compensation, ajournement, résultat incomplet, classement avec ex æquo.

```bash
cd backend && ./mvnw test        # Windows : mvnw.cmd test
```

### 12.2 Tests d'API et d'interaction entre services (Postman)
Collection [`postman/gestion-notes.postman_collection.json`](../postman/gestion-notes.postman_collection.json) — **48 requêtes, 57 assertions**, organisées en 6 dossiers qui s'enchaînent (les jetons et identifiants créés sont stockés automatiquement) :

1. Authentification (succès, mauvais mot de passe 401, appel sans jeton 401)
2. Utilisateurs (CRUD, interdiction 403 pour un étudiant)
3. Référentiel (CRUD, validation 400, **création d'étudiant + compte via auth-service**)
4. Notes (calcul de la note finale, doublon 409, bornes 400, étudiant hors filière 400, modification + historique, saisie groupée, **enseignant sur la matière d'un autre 403**)
5. Résultats (calcul orchestré, moyenne attendue 13,8, publication, **note verrouillée 409**, recalcul après publication 409, dépublication)
6. Nettoyage (**suppression refusée tant que des notes existent 409**, puis suppression en cascade)

Résultat de l'exécution sur la pile Docker :

```
│              requests │   48 │  0 failed │
│            assertions │   57 │  0 failed │
```

Exécution en ligne de commande : `npx newman run postman/gestion-notes.postman_collection.json`.

### 12.3 Tests manuels de l'interface
Parcours complet pour les trois rôles (captures d'écran générées automatiquement sur la pile Docker avec les données de démonstration).

## 13. Déploiement

Résumé (détails dans [DEPLOIEMENT.md](DEPLOIEMENT.md)) :

```bash
docker compose up -d --build         # 8 conteneurs
node scripts/seed-demo.mjs           # notes, calcul et publication de démonstration
```

| URL | Service |
|---|---|
| http://localhost:3000 | Application |
| http://localhost:8080 | API Gateway |
| http://localhost:8761 | Tableau de bord Eureka |

Configuration par variables d'environnement (`.env`) : `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_TTL`, `POIDS_CONTROLE`, `CORS_ORIGINS`.

## 14. Difficultés rencontrées et solutions

| Difficulté | Cause | Solution |
|---|---|---|
| Les services utilisant des clients REST ne s'enregistraient pas dans Eureka | Le client Eureka réutilisait notre `RestClient.Builder` annoté `@LoadBalanced` et essayait donc de résoudre son propre serveur… via Eureka | Deux beans : un builder `@Primary` simple (utilisé par le framework) et un builder `@LoadBalanced` injecté explicitement par qualificateur dans nos clients |
| Erreur `function lower(bytea) does not exist` sur la recherche d'étudiants | Paramètre JPQL `null` dans `lower(:q)` : PostgreSQL ne peut pas en déduire le type | Le motif `LIKE` est construit côté Java et n'est jamais `null` (`%` pour « tout ») |
| Cohérence sans clés étrangères entre bases | Pattern *database per service* | Vérifications REST avant écriture / suppression, dénormalisation contrôlée (`filiereId`, `semestre` dans `note`), libellés copiés dans `resultat` |
| Empêcher la modification des notes publiées | Les notes et les résultats sont dans deux services | Verrouillage explicite des notes par resultats-service via une API dédiée lors de la publication |
| Usurpation d'identité via les en-têtes | Les services font confiance au gateway | Le gateway efface les en-têtes `X-User-*` entrants ; services non exposés |
| Spring Boot 4 / Jackson 3 | Changement de paquet (`tools.jackson`), starters renommés (`spring-boot-starter-webmvc`) | Projets générés depuis start.spring.io puis adaptés |
| Exécution sous Windows | Fins de ligne CRLF cassant `mvnw` dans l'image Linux | `.gitattributes` (LF pour `mvnw`) + conversion dans le Dockerfile ; scripts PowerShell ; `mvnw.cmd` |

## 15. Limites et perspectives

- **Résilience** : ajouter Resilience4j (circuit breaker, retry) sur les appels inter-services.
- **Cohérence** : remplacer l'appel synchrone de verrouillage par un événement (Kafka/RabbitMQ) ou une saga pour une cohérence garantie en cas de panne au milieu de la publication.
- **Configuration centralisée** : Spring Cloud Config.
- **Observabilité** : traces distribuées (Micrometer Tracing + Zipkin), logs centralisés.
- **Sécurité** : validation du JWT dans chaque service, rafraîchissement des jetons, mTLS interne.
- **Migrations de schéma** : Flyway au lieu de `ddl-auto: update` en production.
- **Fonctionnel** : relevé de notes PDF, import/export Excel des notes, sessions de rattrapage distinctes, notifications aux étudiants lors de la publication.

# Documentation des API REST

Toutes les requêtes passent par l'**API Gateway** : `http://localhost:8080`.
Format d'échange : **JSON** (UTF-8). Authentification : en-tête `Authorization: Bearer <jwt>` obtenu via `POST /api/auth/login`.

Le gateway vérifie le jeton puis transmet l'identité aux microservices via les en-têtes `X-User-Id`, `X-User-Name`, `X-User-Role`, `X-Etudiant-Id` (les en-têtes envoyés par le client sont supprimés).

Rôles : **ADMIN** (administration), **ENSEIGNANT**, **ETUDIANT**.

## Format des erreurs

```json
{
  "timestamp": "2026-12-14T00:46:32Z",
  "status": 409,
  "error": "Conflict",
  "message": "Resultats publies : la note est verrouillee (depublier les resultats pour la modifier)",
  "details": { "noteExamen": "doit etre inferieur ou egal a 20" }
}
```

| Code | Signification |
|------|---------------|
| 400 | Données invalides (validation Bean Validation, règle métier) |
| 401 | Jeton absent, invalide ou expiré (rejeté par le gateway) |
| 403 | Rôle insuffisant ou ressource d'un autre utilisateur |
| 404 | Ressource introuvable |
| 409 | Conflit : doublon, ressource utilisée, notes verrouillées, résultats déjà publiés |
| 502 / 503 | Un microservice appelé est en erreur / indisponible |

---

## 1. auth-service (port interne 8081)

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| POST | `/api/auth/login` | public | Connexion, renvoie `{ token, expiresIn, user }` |
| GET | `/api/auth/me` | connecté | Profil de l'utilisateur connecté |
| GET | `/api/users?role=ENSEIGNANT` | ADMIN | Liste des comptes (filtre de rôle optionnel) |
| GET | `/api/users/{id}` | ADMIN | Détail d'un compte |
| POST | `/api/users` | ADMIN | Créer un compte |
| PUT | `/api/users/{id}` | ADMIN | Modifier (mot de passe optionnel) |
| DELETE | `/api/users/{id}` | ADMIN | Supprimer (pas son propre compte) |

```http
POST /api/auth/login
{ "username": "admin", "password": "admin123" }
```
```json
{ "token": "eyJhbGciOiJIUzI1NiJ9...", "expiresIn": 28800,
  "user": { "id": 1, "username": "admin", "nomComplet": "Dounia Administratrice", "role": "ADMIN", "etudiantId": null, "actif": true } }
```

Corps `POST/PUT /api/users` :
```json
{ "username": "prof.idrissi", "email": "idrissi@feg.ma", "nomComplet": "Ali Idrissi",
  "password": "secret123", "role": "ENSEIGNANT", "etudiantId": null, "actif": true }
```

## 2. academic-service (port interne 8082)

### Filières
| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/filieres` | connecté | Liste |
| GET | `/api/filieres/{id}` | connecté | Détail |
| POST / PUT | `/api/filieres[/{id}]` | ADMIN | `{ "code": "GEMD", "nom": "...", "departement": "Gestion" }` |
| DELETE | `/api/filieres/{id}` | ADMIN | 409 si matières ou étudiants rattachés |

### Matières — « Gérer les matières »
| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/matieres?filiereId=&semestre=&enseignantId=` | connecté | Recherche multicritère |
| GET | `/api/matieres/{id}` | connecté | Détail |
| POST | `/api/matieres` | ADMIN | Créer |
| PUT | `/api/matieres/{id}` | ADMIN | Modifier (coefficient, enseignant responsable...) |
| DELETE | `/api/matieres/{id}` | ADMIN | **Appel inter-services** à notes-service : 409 si des notes existent |

```json
{ "code": "GEMD101", "intitule": "Marketing digital", "coefficient": 3, "semestre": "S1",
  "filiereId": 1, "enseignantId": 2, "enseignantNom": "Youssef Alami" }
```
Validation : coefficient 0,5 à 10 ; semestre `S1`…`S6` ; code unique.

### Étudiants
| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/etudiants?filiereId=&q=` | ADMIN, ENSEIGNANT | Recherche (nom, prénom, CNE) |
| GET | `/api/etudiants/me` | ETUDIANT | Son dossier |
| GET | `/api/etudiants/{id}` | connecté | Un étudiant ne voit que le sien (403 sinon) |
| POST | `/api/etudiants` | ADMIN | Créer ; si `creerCompte=true` → **appel à auth-service** (identifiant et mot de passe = CNE) |
| PUT | `/api/etudiants/{id}` | ADMIN | Modifier |
| DELETE | `/api/etudiants/{id}` | ADMIN | 409 si notes (**appel notes-service**), supprime le compte (**appel auth-service**) |

## 3. notes-service (port interne 8083) — « Saisir et modifier les notes »

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/notes?matiereId=&etudiantId=&filiereId=&semestre=&annee=` | ADMIN, ENSEIGNANT* | Recherche (*enseignant : `matiereId` obligatoire et doit être sa matière) |
| GET | `/api/notes/{id}` | ADMIN, ENSEIGNANT* | Détail |
| POST | `/api/notes` | ADMIN, ENSEIGNANT* | Saisie unitaire (409 si déjà saisie) |
| POST | `/api/notes/saisie-groupee` | ADMIN, ENSEIGNANT* | Saisie / mise à jour de toute une matière |
| PUT | `/api/notes/{id}` | ADMIN, ENSEIGNANT* | Modification avec **motif obligatoire**, historisée |
| DELETE | `/api/notes/{id}` | ADMIN | Suppression (si non verrouillée) |
| GET | `/api/notes/{id}/historique` | ADMIN, ENSEIGNANT* | Historique des modifications |
| GET | `/api/notes/statistiques?matiereId=&annee=` | ADMIN, ENSEIGNANT* | Moyenne, min, max, écart-type, taux de réussite |
| GET | `/api/notes/regle-calcul` | connecté | Pondérations en vigueur |
| GET | `/api/notes/count?matiereId=\|etudiantId=` | connecté | Usage inter-services (intégrité) |
| POST | `/api/notes/verrouillage` | ADMIN | Usage inter-services (publication) |

Contrôles effectués à chaque saisie : notes entre 0 et 20 ; **appel à academic-service** pour vérifier la matière, que l'enseignant en est responsable et que les étudiants sont inscrits dans la filière de la matière ; refus (409) si la note est verrouillée.

```http
POST /api/notes/saisie-groupee
{ "matiereId": 1, "anneeUniversitaire": "2026/2027", "motif": "Saisie session normale",
  "notes": [ { "etudiantId": 1, "noteControle": 16, "noteExamen": 15.5, "noteRattrapage": null },
             { "etudiantId": 2, "noteControle": 9,  "noteExamen": 11 } ] }
```
```json
{ "crees": 2, "modifies": 0, "ignores": 0, "notes": [ { "id": 31, "noteFinale": 15.7, "verrouille": false, ... } ] }
```

**Note finale** = `max(CC × 0,4 + Examen × 0,6 , Rattrapage)` — Examen seul s'il n'y a pas de CC ; pas de note finale sans examen ni rattrapage. Le poids est configurable (`POIDS_CONTROLE`).

## 4. resultats-service (port interne 8084) — « Calculer les moyennes, consulter et publier les résultats »

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| POST | `/api/resultats/calculer` | ADMIN | Calcul / recalcul d'une session (orchestration academic + notes) |
| POST | `/api/resultats/publier` | ADMIN | Publication + **verrouillage des notes** (notes-service). `force=true` si résultats incomplets |
| POST | `/api/resultats/depublier` | ADMIN | Retour en brouillon + déverrouillage |
| GET | `/api/resultats?filiereId=&semestre=&annee=&statut=` | ADMIN, ENSEIGNANT | Liste classée par rang |
| GET | `/api/resultats/statistiques?filiereId=&semestre=&annee=` | ADMIN, ENSEIGNANT | Effectif, décisions, mentions, taux de réussite |
| GET | `/api/resultats/me` | ETUDIANT | Ses résultats **publiés** uniquement |
| GET | `/api/resultats/{id}` | connecté | Un étudiant ne voit que son résultat publié |
| DELETE | `/api/resultats/{id}` | ADMIN | Supprimer un brouillon |

Corps des opérations de session :
```json
{ "filiereId": 1, "semestre": "S1", "anneeUniversitaire": "2026/2027", "force": false }
```

Exemple de résultat :
```json
{ "id": 14, "cne": "R130045871", "etudiantNom": "ALAHIAN Jamila", "filiereCode": "GEMD", "semestre": "S1",
  "anneeUniversitaire": "2026/2027", "moyenne": 14.86, "mention": "Bien", "decision": "ADMIS", "rang": 2,
  "complet": true, "statut": "PUBLIE",
  "lignes": [ { "matiereCode": "GEMD101", "intitule": "Marketing digital", "coefficient": 3, "noteFinale": 15.7, "statut": "VALIDE" } ] }
```

**Règles de délibération** (configurables dans `application.yml`) :
- moyenne = Σ(note × coefficient) / Σ coefficients ;
- **ADMIS** si moyenne ≥ 10 et aucune note < 5 (note éliminatoire) ;
- **AJOURNÉ** si moyenne < 7 ;
- **RATTRAPAGE** dans les autres cas ;
- **INCOMPLET** si une note manque (pas de moyenne) ;
- mention (si admis) : Très bien ≥ 16, Bien ≥ 14, Assez bien ≥ 12, Passable ;
- matière : VALIDÉE (≥ 10), COMPENSÉE (< 10 mais semestre admis), NON VALIDÉE, NON SAISIE ;
- rang par moyenne décroissante, ex æquo au même rang.

## Endpoints techniques

| URL | Description |
|---|---|
| `http://localhost:8761` | Tableau de bord Eureka (services enregistrés) |
| `http://localhost:8080/actuator/gateway/routes` | Routes du gateway |
| `/actuator/health` (chaque service) | État de santé |

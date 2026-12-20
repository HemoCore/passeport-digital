# Passeport Digital

Application du projet **B-School Factory** qui montre, pour chaque alternant, les compétences prouvées sur ses projets et validées par un tuteur, un référent ou la responsable pédagogique.

## Structure du dépôt

| Dossier ou fichier | Contenu |
|---|---|
| `backend/` | API Java Spring Boot, en architecture hexagonale |
| `frontend/` | Interface Angular (port 4201) |
| `docs/` | Documentation technique |
| `CONCEPTION.md` | Modèle de données, contrats d'API et liens vers les documents de l'équipe |

## Architecture

**Back-end (Spring Boot, architecture hexagonale)**

| Couche | Contient | Dépend de |
|---|---|---|
| `domain` | modèles métier, ports (interfaces), règles métier | rien |
| `application` | un cas d'utilisation par action, exceptions métier | domaine |
| `infrastructure` | entités JPA, adaptateurs (base, API des autres groupes, e-mails), sécurité, configuration | domaine |
| `presentation` | contrôleurs REST, DTO, gestion des erreurs (`ProblemDetail`) | application, domaine |

Les API des autres groupes (`bsf-auth`, Portail, Référentiel) sont des **ports** du domaine, avec un adaptateur HTTP et un adaptateur factice pour développer sans elles.

**Front-end (Angular)** : `models` (forme des données), `services` (appels à l'API), `pages` (un composant par écran), avec des signaux. Toutes les règles métier sont dans le back-end.

## Prérequis

- Git
- Docker et Docker Compose
- Java 25 et Maven 3.9 (pour travailler sur le back-end hors Docker)
- Node.js 22.22.3 ou plus récent (ou 24.15 et plus) et pnpm 10 (pour travailler sur le front hors Docker)

## Installation

```bash
git clone <adresse-du-depot>
cd passeport-digital
git checkout develop
```

## Lancement

Le lancement complet avec Docker sera documenté avec la tâche PDP-168 :

```bash
docker compose up
```

| Service | Adresse |
|---|---|
| Interface (Angular) | http://localhost:4201 |
| API (Spring Boot) | http://localhost:8080 |
| Base PostgreSQL | localhost:5432 |

### Back-end seul (sans Docker)

Depuis le dossier `backend/` :

```bash
cd backend
mvn spring-boot:run
```

L'API démarre sur http://localhost:8080 avec le profil `dev`. 

Vérifier qu'elle répond (dans un autre terminal) :

| Besoin | Commande |
|---|---|
| Lancer avec le profil recette | `SPRING_PROFILES_ACTIVE=recette mvn spring-boot:run` |
| Lancer avec le profil prod | `SPRING_PROFILES_ACTIVE=prod mvn spring-boot:run` |
| Changer de port | `SERVER_PORT=8081 mvn spring-boot:run` |
| Compiler | `mvn compile` |
| Lancer les tests | `mvn test` |

### Front-end seul (sans Docker)

Le front utilise **Angular 22** (22.3), TypeScript 6 et pnpm. Angular CLI est installé avec le projet : pas besoin de l'installer globalement.

Depuis le dossier `frontend/` :

```bash
cd frontend
pnpm install
pnpm start
```

L'interface démarre sur http://localhost:4201 (`/alternant/tableau-de-bord` pour l'espace alternant, `/validateur/tableau-de-bord` pour l'espace validateur). La page se recharge à chaque modification.

| Besoin | Commande |
|---|---|
| Compiler | `pnpm build` (résultat dans `dist/passeport/`) |
| Lancer les tests | `pnpm test` |
| Créer un composant | `pnpm ng generate component pages/<espace>/<page>/<nom> --flat` |
| Vérifier les versions | `pnpm ng version` |

La charte graphique (couleurs, police Inter, tailles) est définie en variables CSS dans `frontend/src/styles/_tokens.scss` : les composants utilisent ces variables, jamais de valeurs en dur.

### Format des erreurs de l'API

Toutes les erreurs ont la même forme, sans trace technique :

```json
{
  "timestamp": "2026-12-17T16:30:00Z",
  "status": 404,
  "code": "RESOURCE_NOT_FOUND",
  "message": "Ressource introuvable.",
  "path": "/api/v1/inconnu"
}
```

`code` est stable et en anglais (`UNAUTHENTICATED`, `ACCESS_DENIED`, `RESOURCE_NOT_FOUND`, `INVALID_REQUEST`, `INTERNAL_ERROR`, et les codes métier en 422) ; `message` est en français, destiné à l'utilisateur.

## Conventions

### Branches

| Branche | Rôle | Fusion |
|---|---|---|
| `main` | Versions stables, une par fin de sprint | Pull request depuis `develop`, méthode **Merge** |
| `develop` | Intégration du travail en cours | Pull request depuis une branche de ticket, méthode **Squash** |
| `feature/PDP-xx-sujet` | Un ticket Jira, créée depuis `develop` | — |
| `fix/PDP-xx-sujet` | Correction d'un bogue | — |

Exemple : `feature/PDP-73-submit-proof`.

### Commits

En anglais, au format `type(PDP-xx): description`.

| Type | Quand |
|---|---|
| `feat` | Nouvelle fonctionnalité |
| `fix` | Correction de bogue |
| `refactor` | Réorganisation du code sans changement de comportement |
| `docs` | Documentation |
| `test` | Ajout ou modification de tests |
| `chore` | Configuration, outillage |

Exemple : `feat(PDP-73): save a proof with its skills`.

### Pull requests

- Une pull request par ticket, vers `develop`.
- Au moins **une relecture** approuvée avant la fusion.
- Les tests passent avant la fusion.
- `develop` est fusionnée dans `main` à la fin de chaque sprint.


### Règles communes avec les autres groupes

- Utilisateurs, tuteurs et référents lus par l'API de `bsf-auth` ; projets et livrables par l'API du Portail ; compétences par l'API du Référentiel (désignées par leur **code**).
- Contrats d'API : dépôt commun `bsf-contracts`.
- Aucun secret dans le code : configuration par variables d'environnement.
- Uniquement des données fictives.

## Liens

- Backlog Jira : https://olfa-laarif.atlassian.net/browse/PDP
- Maquettes Figma : https://www.figma.com/design/XgHa3XLQDeIZK3Wz4MUFPX

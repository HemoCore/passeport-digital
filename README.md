# Passeport Digital

Application du projet **B-School Factory** qui montre, pour chaque alternant, les compétences prouvées sur ses projets et validées par un tuteur, un référent ou la responsable pédagogique.

## Structure du dépôt

| Dossier ou fichier | Contenu |
|---|---|
| `backend/` | API Java Spring Boot, en architecture hexagonale |
| `frontend/` | Interface Angular (port 4201) |
| `docs/` | Documentation technique |
| `docker-compose.yml` | Lancement local du front, du back et de la base avec Docker |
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

### Avec Docker (application complète)

Une seule commande construit et lance le front, le back et la base. Seul Docker est nécessaire : Java, Maven, Node et pnpm sont dans les images.

Depuis la racine du dépôt :

```bash
cp .env.example .env      # une seule fois, puis adapter les valeurs si besoin
docker compose up --build
```

La première construction prend quelques minutes (téléchargement des images et des dépendances), les suivantes sont plus rapides. L'application est prête quand les quatre conteneurs sont lancés.

| Service | Conteneur | Adresse |
|---|---|---|
| Interface (Angular servi par Nginx) | `passeport-frontend` | http://localhost:4201 |
| API (Spring Boot, profil `dev`) | `passeport-backend` | http://localhost:8080 |
| Base PostgreSQL 18 | `passeport-db` | localhost:5432 |
| Mock de l'API du Référentiel (Prism) | `passeport-referentiel-mock` | http://localhost:4012 |

Les services démarrent dans l'ordre : la base et le mock du Référentiel, puis l'API quand ils sont prêts, puis l'interface quand l'API répond. L'interface transmet les appels `/api/` à l'API : http://localhost:4201/api/v1/status répond comme http://localhost:8080/api/v1/status.

| Besoin | Commande |
|---|---|
| Lancer en arrière-plan | `docker compose up -d --build --wait` |
| Voir l'état des conteneurs | `docker compose ps` (état `healthy`) |
| Suivre les journaux | `docker compose logs -f backend` (ou `frontend`, `db`, `referentiel-mock`) |
| Prendre en compte une modification du code | `docker compose up -d --build --wait` |
| Tout arrêter (données gardées) | `docker compose down` |
| Repartir d'une base vide | `docker compose down -v`, puis `docker compose up -d --build --wait` |

Les conteneurs lancent le code tel qu'il était au moment de la construction : pas de rechargement automatique. Pour développer, lancer seulement la base dans Docker et le front ou le back sur le poste (sections suivantes).

Toute l'équipe utilise les mêmes versions, fixées dans les Dockerfile :

| Outil | Version | Fichier |
|---|---|---|
| Java (JRE) et Maven | 25 et 3.9.12 | `backend/Dockerfile` |
| Node.js et pnpm | 22.23.3 et 10.28.0 | `frontend/Dockerfile`, `frontend/package.json` |
| Nginx | 1.30 | `frontend/Dockerfile`, configuration dans `frontend/nginx/` |
| PostgreSQL | 18 | `docker-compose.yml` |
| Prism (mock du Référentiel) | 5.15.10 | `docker-compose.yml` |

### Base de données

Le Passeport a sa propre base PostgreSQL 18 (service `db`, conteneur `passeport-db`). Pour développer le front ou le back sur le poste, lancer la base seule, depuis la racine du dépôt :

```bash
cp .env.example .env      # une seule fois, puis adapter les valeurs si besoin
docker compose up -d --wait db
```

| Besoin | Commande |
|---|---|
| Vérifier que la base tourne | `docker compose ps` (état `healthy`) |
| Arrêter la base (données gardées) | `docker compose down` |
| Repartir d'une base vide | `docker compose down -v`, puis `docker compose up -d --wait db` |
| Ouvrir une console SQL | `docker exec -it passeport-db psql -U passeport -d passeport` |

**Configuration** : le fichier `.env` (jamais commité, modèle dans `.env.example`) contient des valeurs fictives pour le poste local.

| Variable | Rôle | Valeur locale par défaut |
|---|---|---|
| `DB_NAME` | Nom de la base | `passeport` |
| `DB_USERNAME` | Utilisateur | `passeport` |
| `DB_PASSWORD` | Mot de passe | `passeport` |
| `DB_PORT` | Port de la base sur le poste | `5432` |
| `DB_URL` | Adresse JDBC complète (recette et prod, obligatoire) | construite à partir de `DB_PORT` et `DB_NAME` en `dev` |
| `API_PORT` | Port de l'API sur le poste (`docker compose up`) | `8080` |
| `FRONT_PORT` | Port de l'interface sur le poste (`docker compose up`) | `4201` |
| `REFERENTIEL_MOCK_PORT` | Port du mock du Référentiel sur le poste | `4012` |
| `REFERENTIEL_URL` | Adresse de l'API du Référentiel (recette et prod, obligatoire) | le mock (`http://localhost:4012`) en `dev` |
| `REFERENTIEL_TIMEOUT` | Délai d'attente des appels au Référentiel | `5s` en `dev`, `60s` sinon (réveil de l'hébergement) |
| `REFERENTIEL_CACHE_TTL` | Durée du cache des compétences, entre 5 et 15 minutes (sinon l'API refuse de démarrer) | `10m` |
| `AUTH_ISSUER` | Adresse de `bsf-auth` : page de connexion et émetteur des jetons (recette et prod, obligatoire) | `http://localhost:9000` en `dev` |
| `AUTH_CLIENT_ID` | Client OIDC public du Passeport (recette et prod, obligatoire) | `passeport-dev` en `dev` |
| `AUTH_JWKS_URI` | Clé publique de `bsf-auth`, vue depuis le back-end | `AUTH_ISSUER` + `/.well-known/jwks.json` |
| `AUTH_TEST_TOKENS_ENABLED` | Générateur de jetons de test, en `dev` seulement | `false` |
| `AUTH_TEST_TOKENS_LIFETIME` | Durée des jetons de test (`1m` pour tester l'expiration) | `30m` |

Si le port 5432 est déjà pris par une autre base, mettre `DB_PORT=5433` dans `.env` **et** lancer le back-end avec la même valeur (`DB_PORT=5433 mvn spring-boot:run`) : Spring ne lit pas le fichier `.env`.

En recette et en prod, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `AUTH_ISSUER` et `AUTH_CLIENT_ID` sont obligatoires : sans elles, l'API refuse de démarrer.

**Migrations** : les tables sont créées par Flyway, à partir des scripts de `backend/src/main/resources/db/migration/` (`V1__create_passeport_tables.sql` pour les 6 tables). Elles s'appliquent automatiquement au démarrage du back-end. Au démarrage, Hibernate vérifie aussi que les entités JPA correspondent aux tables, sans jamais les modifier.

Pour changer le schéma, ajouter un nouveau script `V2__description.sql`, `V3__…` : ne jamais modifier une migration déjà fusionnée dans `develop`, car Flyway refuserait de démarrer sur les bases où elle a déjà été appliquée.

### Mock de l'API du Référentiel

En développement, le back-end lit les compétences dans un mock de l'API du Référentiel (easy-api), servi par Prism, au lieu de la vraie API qui s'endort après 15 minutes sans appel. Depuis la racine du dépôt :

```bash
docker compose up -d --wait referentiel-mock
curl http://localhost:4012/api/skills/code/JAVA
```

Le mock est décrit dans `docs/contracts/referentiel/mock.yaml`, à partir de la spécification publiée par l'API (`openapi.json`). Il contient les 10 codes de démo communs (JAVA, SPRING_BOOT, ANGULAR, TYPESCRIPT, SQL, POSTGRESQL, DOCKER, GIT, SCRUM, TRAVAIL_EQUIPE) et JQUERY, en `DEPRECATED` pour tester « Compétence archivée » (elle n'existe que dans le mock). Un autre code renvoie 404.

| Besoin | Commande |
|---|---|
| Lire tout le référentiel | `curl "http://localhost:4012/api/skills?size=100"` |
| Lire une compétence | `curl http://localhost:4012/api/skills/code/SPRING_BOOT` (code en majuscules) |
| Ajouter une compétence au mock | Dans `mock.yaml` : un bloc dans `x-skills`, une entrée dans la liste, une route `/api/skills/code/CODE` ; puis `docker compose restart referentiel-mock` |
| Mettre à jour la spécification du Référentiel | `curl -o docs/contracts/referentiel/openapi.json https://easy-api-319m.onrender.com/v3/api-docs` (jusqu'à 60 s si l'API dort) |

La documentation du Référentiel (guide d'intégration, référence de l'API, modèle de données, requêtes prêtes à l'emploi) est dans `docs/contracts/referentiel/`.

**Cache** : le back-end garde tout le référentiel en mémoire (10 minutes par défaut, `REFERENTIEL_CACHE_TTL`) et le charge en arrière-plan dès son démarrage. Une fois le cache rempli, l'utilisateur n'attend jamais l'API : un cache périmé est servi tout de suite pendant son rechargement, et il reste servi si l'API est en panne.

**Avant une démo avec la vraie API** : l'API du Référentiel s'endort après 15 minutes sans appel et met 30 à 60 secondes à se réveiller. La réveiller une minute avant, puis vérifier qu'elle répond `{"status":"UP"}` :

```bash
curl https://easy-api-319m.onrender.com/actuator/health
```

### Connexion

L'utilisateur se connecte sur la page de `bsf-auth` (Portail), puis revient sur `/callback`. Le front demande les adresses à l'API (`GET /api/v1/auth/config`) : rien n'est à changer dans le code Angular selon l'environnement.

| Rôle dans le jeton | Espace ouvert |
|---|---|
| `ALTERNANT` | `/alternant` |
| `TUTEUR`, `REFERENT_M2I`, `REFERENT_MAALSI`, `RESPONSABLE_PEDAGOGIQUE` | `/validateur` |
| `ADMINISTRATEUR`, `PORTEUR`, `EXPERT` | aucun : « Accès refusé » |

**Avec le `bsf-auth` en ligne** (données fictives seulement, pas d'appels en boucle : le service est payant) : mettre cette ligne dans `.env`, sans barre à la fin. Les comptes sont dans le [README de `bsf-auth`](https://github.com/AsKing07/bsf-auth#comptes-pour-essayer) ; le mot de passe se demande en privé et ne s'écrit ni dans le dépôt, ni dans un ticket.

```
AUTH_ISSUER=https://bsf-auth.greensand-95c08554.belgiumcentral.azurecontainerapps.io
```

**Déconnexion** : « Se déconnecter » efface les jetons, puis ferme la session commune sur `bsf-auth` (`/connect/logout`). Le Portail redemandera donc aussi le mot de passe.

**Sans `bsf-auth`** : mettre `AUTH_TEST_TOKENS_ENABLED=true` dans `.env` (Docker), ou lancer `AUTH_TEST_TOKENS_ENABLED=true mvn spring-boot:run`. La page de connexion est remplacée par une liste d'utilisateurs fictifs, un par rôle au moins. Le reste du parcours est identique. Pour changer d'utilisateur, se déconnecter, ou ouvrir un nouvel onglet : chaque onglet a sa propre connexion. Le générateur n'existe que dans le profil `dev` ; en recette et en prod, la variable est ignorée.

Obtenir un jeton pour curl ou Postman (`alice`, `hugo`, `ines`, `claire`, `david`, `gabriel`, `fanny`, `emilie`, `leo`, `adam`) :

```bash
curl -X POST "http://localhost:8080/api/dev-auth/tokens?user=claire"
```

**Dans le code**

| Besoin | Comment |
|---|---|
| Réserver une route de l'API à un espace | la placer sous `/api/v1/apprentice/` ou `/api/v1/validator/` : rien à ajouter. Pour une autre adresse : `@PreAuthorize("hasAuthority('SPACE_VALIDATOR')")` (ou `SPACE_APPRENTICE`) |
| Connaître l'utilisateur dans un contrôleur | paramètre `@AuthenticationPrincipal CurrentUser user` |
| Savoir si l'utilisateur est référent d'une formation | `user.isReferentOf("M2I")` ; `RESPONSABLE_PEDAGOGIQUE`, chargée des deux formations, est à vérifier à part |
| Appeler `bsf-auth` ou le Portail depuis un adaptateur | le jeton de l'utilisateur est dans `CurrentUserAuthentication.getCredentials().getTokenValue()` ; ne pas le conserver après la requête |
| Appeler l'API depuis le front | `HttpClient` avec une adresse `/api/v1/…` : le jeton est ajouté tout seul |
| Garder la saisie d'un formulaire si la connexion est relancée | `<form [formGroup]="form" appKeepDraft="cle-du-formulaire">` (directive `KeepDraft`) |

Toute nouvelle route de l'API est fermée par défaut : il faut un jeton et un rôle du Passeport. Le rôle ne suffit pas toujours : vérifier aussi dans le cas d'utilisation que la donnée concerne bien l'utilisateur (son passeport, son alternant, sa formation).

Le navigateur n'autorise le calcul PKCE qu'en `https` ou sur `localhost` : ouvrir l'application par le nom ou l'adresse IP d'un autre poste en `http` ne permet pas de se connecter.

### Back-end seul (sans Docker)

Prérequis : la base et le mock du Référentiel sont lancés (`docker compose up -d --wait db referentiel-mock`). Si l'application complète tourne dans Docker, libérer d'abord les ports 8080 et 4201 avec `docker compose stop backend frontend`. Depuis le dossier `backend/` :

```bash
cd backend
mvn spring-boot:run
```

L'API démarre sur http://localhost:8080 avec le profil `dev`. 

Vérifier qu'elle répond (dans un autre terminal) :

```bash
curl http://localhost:8080/api/v1/status
```

Réponse attendue : `{"status":"UP","application":"passeport","version":"0.1.0-SNAPSHOT","profiles":["dev"],"timestamp":"…"}`.

| Besoin | Commande |
|---|---|
| Lancer avec le profil recette | `SPRING_PROFILES_ACTIVE=recette mvn spring-boot:run` |
| Lancer avec le profil prod | `SPRING_PROFILES_ACTIVE=prod mvn spring-boot:run` |
| Changer de port | `SERVER_PORT=8081 mvn spring-boot:run` |
| Compiler | `mvn compile` |
| Lancer les tests unitaires (`…Test`) | `mvn test` |
| Lancer tous les tests, intégration comprise (`…IT`, Docker nécessaire) | `mvn verify` |

### Front-end seul (sans Docker)

Le front utilise **Angular 22** (22.3), TypeScript 6 et pnpm. Angular CLI est installé avec le projet : pas besoin de l'installer globalement.

Si l'application complète tourne dans Docker, libérer d'abord le port 4201 avec `docker compose stop frontend`. Depuis le dossier `frontend/` :

```bash
cd frontend
pnpm install
pnpm start
```

L'interface démarre sur http://localhost:4201 et ouvre l'espace de l'utilisateur connecté. Les appels `/api/` sont transmis au back-end sur le port 8080 (`proxy.conf.json`), qui doit être lancé. La page se recharge à chaque modification.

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
| `fix/PDP-xx-sujet` | Correction d'un bug | — |

Exemple : `feature/PDP-73-submit-proof`.

### Commits

En anglais, au format `type(PDP-xx): description`.

| Type | Quand |
|---|---|
| `feat` | Nouvelle fonctionnalité |
| `fix` | Correction de bug |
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

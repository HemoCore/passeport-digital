# Modèle de données

Ce document décrit les objets manipulés par l'API (ce que l'application consommatrice reçoit et envoie),
puis le schéma de la base PostgreSQL qui les stocke.

- [Vue d'ensemble](#vue-densemble)
- [Objets de l'API](#objets-de-lapi)
- [Listes fermées](#listes-fermées)
- [Règles et contraintes](#règles-et-contraintes)
- [Schéma de la base de données](#schéma-de-la-base-de-données)
- [Données d'exemple](#données-dexemple)
- [Faire évoluer le modèle](#faire-évoluer-le-modèle)

## Vue d'ensemble

```mermaid
classDiagram
    direction LR
    class Category {
        id : entier
        code : texte unique, immuable
        name : texte
        description : texte ?
        parentId : entier ?
    }
    class Skill {
        id : entier
        code : texte unique, immuable
        name : texte
        description : texte ?
        type : SkillType
        status : SkillStatus
        aliases : liste de textes
        tags : liste de textes
        levels : 4 niveaux
        createdAt : date
        updatedAt : date
    }
    class ProficiencyLevel {
        level : 1 à 4
        label : texte
        description : texte
    }
    Category "0..1" <-- "*" Category : parent
    Category "1" <-- "*" Skill : categoryId
    Skill "1" *-- "4" ProficiencyLevel : levels
```

- Une **catégorie** range des compétences. Les catégories forment un arbre : une catégorie peut avoir une
  catégorie parente, sans limite de profondeur.
- Une **compétence** appartient à exactement une catégorie (une feuille ou non de l'arbre).
- L'**échelle de maîtrise** a 4 niveaux communs à tout le référentiel. Chaque compétence peut préciser,
  pour chaque niveau, ce qu'il signifie pour elle ; sinon, la description générique s'applique.

Ce que l'API **ne stocke pas** : les personnes, les projets, les évaluations et les besoins. Ils appartiennent
à l'application consommatrice, qui les relie au référentiel par le `code` de compétence et un niveau de 1 à 4.

```mermaid
flowchart LR
    subgraph easy-api [easy-api : référentiel]
        S[Compétence<br/>code = SPRING_BOOT]
        L[Échelle 1 à 4]
    end
    subgraph app [Application consommatrice]
        P[Personne] -->|"évaluée à 3 sur"| E1[(SPRING_BOOT, 3)]
        R[Projet] -->|"requiert 4 sur"| E2[(SPRING_BOOT, 4)]
    end
    E1 -.référence.-> S
    E2 -.référence.-> S
    E1 -.niveau.-> L
    E2 -.niveau.-> L
```

## Objets de l'API

### Skill (compétence)

Renvoyé par `GET /api/skills`, `GET /api/skills/{id}`, `GET /api/skills/code/{code}` et les opérations d'écriture.

| Champ | Type JSON | Toujours présent | Description |
|---|---|---|---|
| `id` | entier | oui | Identifiant technique attribué par la base. **Peut différer d'un environnement à l'autre** : ne pas le stocker comme référence durable. |
| `code` | texte | oui | Identifiant fonctionnel stable, unique, en majuscules (`SPRING_BOOT`). **C'est la référence à stocker.** |
| `name` | texte | oui | Nom affiché (`Spring Boot`). Peut être modifié. |
| `description` | texte ou `null` | oui | Ce que recouvre la compétence. |
| `type` | texte (énumération) | oui | `HARD_SKILL`, `SOFT_SKILL`, `LANGUAGE` ou `TOOL`. Voir [Listes fermées](#listes-fermées). |
| `status` | texte (énumération) | oui | `DRAFT`, `ACTIVE` ou `DEPRECATED`. Voir [Cycle de vie](#cycle-de-vie-dune-compétence-status). |
| `category` | objet | oui | Résumé de la catégorie : `{ id, code, name }`. |
| `aliases` | liste de textes | oui (éventuellement vide) | Synonymes (`SB`, `Spring`), triés alphabétiquement. Utilisés par la recherche `q`. |
| `tags` | liste de textes | oui (éventuellement vide) | Mots-clés transverses en minuscules (`backend`, `java`), triés. Utilisés par le filtre `tag`. |
| `levels` | liste de 4 objets | oui | Les niveaux 1 à 4, dans l'ordre, avec `level`, `label` et `description`. |
| `createdAt` | texte (date ISO 8601, UTC) | oui | Date de création. |
| `updatedAt` | texte (date ISO 8601, UTC) | oui | Date de dernière modification, changement de statut compris. |

Exemple réel :

```json
{
  "id": 20,
  "code": "SPRING_BOOT",
  "name": "Spring Boot",
  "description": "Conception d'API et de services avec le framework Spring Boot.",
  "type": "HARD_SKILL",
  "status": "ACTIVE",
  "category": { "id": 9, "code": "DEV_BACKEND", "name": "Développement backend" },
  "aliases": ["SB", "Spring"],
  "tags": ["backend", "framework", "java"],
  "levels": [
    { "level": 1, "label": "Non maîtrisé", "description": "N'a jamais utilisé Spring Boot." },
    { "level": 2, "label": "Notions", "description": "Sait créer un CRUD simple en suivant un tutoriel ou un exemple." },
    { "level": 3, "label": "Autonome", "description": "Conçoit, teste et déploie seul une API complète (sécurité, persistance, erreurs)." },
    { "level": 4, "label": "Expert", "description": "Définit l'architecture, optimise les performances et forme l'équipe." }
  ],
  "createdAt": "2026-11-27T12:16:55.173565Z",
  "updatedAt": "2026-11-27T12:16:55.173565Z"
}
```

### Corps d'écriture d'une compétence (`SkillRequest`)

Envoyé à `POST /api/skills` et `PUT /api/skills/{id}`.

| Champ | Type | Obligatoire | Contraintes |
|---|---|---|---|
| `code` | texte | oui | 1 à 64 caractères, lettres, chiffres et `_` uniquement. Converti en majuscules. Unique. Identique au code existant en modification. |
| `name` | texte | oui | 1 à 255 caractères, espaces de début et de fin retirés. |
| `description` | texte | non | 2000 caractères maximum. Une chaîne vide devient `null`. |
| `type` | texte | oui | Une valeur de `GET /api/skill-types`. |
| `categoryId` | entier | oui | Identifiant d'une catégorie existante. |
| `aliases` | liste de textes | non | 20 maximum, chacun de 1 à 100 caractères. Doublons ignorés. |
| `tags` | liste de textes | non | 20 maximum, chacun de 1 à 50 caractères. Convertis en minuscules, doublons ignorés. |
| `levelDescriptions` | liste d'objets | non | 4 maximum, chacun `{ "level": 1 à 4, "description": 1 à 1000 caractères }`, un seul par niveau. |

Le statut ne fait pas partie du corps : il change uniquement par `POST /api/skills/{id}/activate` et `/deprecate`.

### Category (catégorie)

Deux représentations :

- **Nœud d'arbre** (`GET /api/categories`) : `{ id, code, name, description, children: [nœuds] }`.
  Les enfants de chaque nœud sont triés par nom (ordre alphabétique français).
- **Catégorie seule** (`GET /api/categories/{id}`, écritures) : `{ id, code, name, description, parentId }`,
  où `parentId` vaut `null` pour une catégorie racine.

Corps d'écriture (`CategoryRequest`) :

| Champ | Type | Obligatoire | Contraintes |
|---|---|---|---|
| `code` | texte | oui | Mêmes règles que pour une compétence : 64 caractères, `[A-Za-z0-9_]`, majuscules, unique, immuable. |
| `name` | texte | oui | 1 à 255 caractères. |
| `description` | texte | non | 2000 caractères maximum. |
| `parentId` | entier | non | Catégorie parente existante. Absent : catégorie racine. |

### Page de résultats

`GET /api/skills` renvoie une page :

```json
{
  "content": [ { "...": "compétences" } ],
  "page": { "size": 20, "number": 0, "totalElements": 21, "totalPages": 2 }
}
```

| Champ | Description |
|---|---|
| `content` | Les éléments de la page (liste vide si la page dépasse la dernière). |
| `page.size` | Taille de page demandée (après plafonnement à 100). |
| `page.number` | Numéro de la page, à partir de 0. |
| `page.totalElements` | Nombre total de résultats pour ces filtres. |
| `page.totalPages` | Nombre total de pages. |

### Erreur (Problem Details, RFC 9457)

Toutes les erreurs ont le type de contenu `application/problem+json` :

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/skills",
  "errors": { "code": "must match \"[A-Za-z0-9_]+\"", "name": "must not be blank" }
}
```

`errors` n'est présent que pour les erreurs de validation de champs. `detail` est en anglais et destiné aux
journaux, pas à l'affichage direct.

## Listes fermées

Ces valeurs sont exposées par l'API avec leurs libellés (`/api/levels`, `/api/skill-types`,
`/api/skill-statuses`) : l'application consommatrice peut les lire plutôt que de les recopier.

### Échelle de maîtrise (`level`)

| Niveau | Libellé | Description générique |
|---|---|---|
| 1 | Non maîtrisé | Aucune pratique de la compétence. |
| 2 | Notions | Connaît les bases, a besoin d'accompagnement pour l'appliquer. |
| 3 | Autonome | Pratique régulière, autonome sur les situations courantes. |
| 4 | Expert | Maîtrise avancée, capable de former les autres et de faire des choix structurants. |

Le niveau est un **entier de 1 à 4**, ordonné : on peut comparer et soustraire des niveaux.

### Types de compétence (`type`)

| Code | Libellé | Exemples |
|---|---|---|
| `HARD_SKILL` | Compétence technique | Java, Spring Boot, SQL, Scrum |
| `SOFT_SKILL` | Savoir-être | Travail en équipe, communication orale |
| `LANGUAGE` | Langue | Anglais, espagnol |
| `TOOL` | Outil ou logiciel | Docker, Figma, Jira |

### Cycle de vie d'une compétence (`status`)

```mermaid
stateDiagram-v2
    [*] --> DRAFT : POST /api/skills
    DRAFT --> ACTIVE : activate
    DRAFT --> [*] : DELETE (brouillon uniquement)
    ACTIVE --> DEPRECATED : deprecate
    DRAFT --> DEPRECATED : deprecate
    DEPRECATED --> DEPRECATED : définitif
```

| Code | Libellé | Signification pour l'application consommatrice |
|---|---|---|
| `DRAFT` | Brouillon | En cours de préparation. Ne pas proposer à l'évaluation. Peut être supprimée. |
| `ACTIVE` | Active | Utilisable : à proposer dans les évaluations et les besoins de projet. |
| `DEPRECATED` | Dépréciée | Ne plus proposer, mais continuer à afficher les évaluations existantes. Définitif. |

## Règles et contraintes

| Règle | Effet côté API |
|---|---|
| Le `code` d'une compétence ou d'une catégorie est unique | 409 à la création si déjà pris |
| Le `code` ne change jamais | 409 si un `PUT` envoie un autre code |
| Les codes sont insensibles à la casse | `spring_boot` est stocké et retrouvé comme `SPRING_BOOT` |
| Une compétence publiée n'est jamais supprimée | `DELETE` d'une compétence `ACTIVE` ou `DEPRECATED` : 409 |
| Une compétence dépréciée ne revient pas | `activate` d'une compétence `DEPRECATED` : 409 |
| Une compétence référence une catégorie existante | 404 si `categoryId` est inconnu |
| Une catégorie utilisée n'est pas supprimable | `DELETE` d'une catégorie avec sous-catégories ou compétences (même dépréciées) : 409 |
| L'arbre des catégories n'a pas de boucle | Déplacer une catégorie sous l'une de ses descendantes : 400 |
| Niveaux de 1 à 4, une description par niveau | 400 sinon |

## Schéma de la base de données

PostgreSQL 17 (Neon en production). Le schéma est géré par des migrations Flyway versionnées dans
[`src/main/resources/db/migration`](../src/main/resources/db/migration) ; Hibernate vérifie au démarrage que
les entités correspondent au schéma (`ddl-auto: validate`).

```mermaid
erDiagram
    categories ||--o{ categories : "parent_id"
    categories ||--o{ skills : "category_id"
    skills ||--o{ skill_aliases : "skill_id"
    skills ||--o{ skill_tags : "skill_id"
    skills ||--o{ skill_level_descriptions : "skill_id"

    categories {
        BIGINT id PK "identité"
        VARCHAR(64) code UK "non null"
        VARCHAR(255) name "non null"
        VARCHAR(2000) description
        BIGINT parent_id FK "vers categories.id"
    }
    skills {
        BIGINT id PK "identité"
        VARCHAR(64) code UK "non null"
        VARCHAR(255) name "non null"
        VARCHAR(2000) description
        VARCHAR(32) type "non null"
        VARCHAR(32) status "non null"
        BIGINT category_id FK "non null"
        TIMESTAMPTZ created_at "non null"
        TIMESTAMPTZ updated_at "non null"
    }
    skill_aliases {
        BIGINT skill_id PK,FK
        VARCHAR(100) alias PK
    }
    skill_tags {
        BIGINT skill_id PK,FK
        VARCHAR(50) tag PK
    }
    skill_level_descriptions {
        BIGINT skill_id PK,FK
        INTEGER proficiency_level PK "entre 1 et 4"
        VARCHAR(1000) description "non null"
    }
```

| Table | Rôle | Clés et index |
|---|---|---|
| `categories` | Catégories et leur arborescence | PK `id`, unique `code`, FK `parent_id` → `categories.id`, index sur `parent_id` |
| `skills` | Compétences | PK `id`, unique `code`, FK `category_id` → `categories.id`, index sur `category_id`, `type`, `status` |
| `skill_aliases` | Synonymes d'une compétence | PK (`skill_id`, `alias`), suppression en cascade avec la compétence |
| `skill_tags` | Mots-clés d'une compétence | PK (`skill_id`, `tag`), index sur `tag`, suppression en cascade |
| `skill_level_descriptions` | Descriptions propres à une compétence par niveau | PK (`skill_id`, `proficiency_level`), `CHECK` 1 à 4, suppression en cascade |
| `flyway_schema_history` | Historique des migrations appliquées (géré par Flyway) | — |

Les descriptions génériques des niveaux, les types et les statuts ne sont pas en base : ils sont définis dans
le code (`ProficiencyLevel`, `SkillType`, `SkillStatus`) et stockés comme texte dans `skills.type` et
`skills.status`.

### Historique des migrations

| Version | Fichier | Contenu |
|---|---|---|
| V1 | `V1__create_products.sql` | Table `products` du squelette initial |
| V2 | `V2__replace_products_with_skills.sql` | Remplace `products` par une table `skills` minimale |
| V3 | `V3__skills_referential.sql` | Référentiel complet : catégories, compétences enrichies, synonymes, tags, niveaux, et données d'exemple |

## Données d'exemple

La migration V3 charge un référentiel de démonstration : 9 catégories et 21 compétences, toutes `ACTIVE`.

```
Gestion de projet (GESTION_PROJET)      Scrum, Jira
Informatique (INFORMATIQUE)
├── Design UX/UI (DESIGN)               Conception UX, Figma
├── Développement backend (DEV_BACKEND) Java, Spring Boot, Node.js
├── Développement frontend (DEV_FRONTEND) TypeScript, React, Angular
├── DevOps et cloud (DEVOPS)            Docker, Kubernetes, Git
└── Données (DATA)                      Python, SQL, PostgreSQL
Langues (LANGUES)                       Anglais, Espagnol
Savoir-être (SAVOIR_ETRE)               Travail en équipe, Communication orale, Résolution de problèmes
```

Quatre compétences ont des descriptions de niveau propres : `SPRING_BOOT`, `SQL`, `ANGLAIS` (niveaux alignés
sur le CECRL : A1, A2-B1, B2, C1-C2) et `TRAVAIL_EQUIPE`. Les autres utilisent l'échelle générique.

Codes des compétences d'exemple : `ANGLAIS`, `ANGULAR`, `COMMUNICATION_ORALE`, `DOCKER`, `ESPAGNOL`, `FIGMA`,
`GIT`, `JAVA`, `JIRA`, `KUBERNETES`, `NODE_JS`, `POSTGRESQL`, `PYTHON`, `REACT`, `RESOLUTION_PROBLEMES`, `SCRUM`,
`SPRING_BOOT`, `SQL`, `TRAVAIL_EQUIPE`, `TYPESCRIPT`, `UX_DESIGN`.

## Faire évoluer le modèle

Pour l'équipe qui maintient l'API :

1. Modifier les entités du domaine (`Skill`, `SkillDetails`, `Category`) et leurs règles.
2. Ajouter une migration **nouvelle** `V4__description.sql` ; ne jamais modifier une migration déjà appliquée,
   Flyway refuserait de démarrer.
3. Mettre à jour les DTO d'exposition et leurs annotations `@Schema` (documentation Swagger).
4. Mettre à jour ce document.

Pour rester compatible avec l'application consommatrice : ajouter des champs plutôt qu'en retirer ou en renommer,
et ne jamais modifier ni réutiliser un code de compétence.

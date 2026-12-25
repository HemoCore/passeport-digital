# Référence de l'API

Description détaillée de chaque endpoint. La version interactive et toujours à jour est le Swagger :
<https://easy-api-319m.onrender.com/swagger-ui.html>.

- [Conventions](#conventions)
- [Compétences](#compétences)
  - [Rechercher des compétences](#rechercher-des-compétences) · [Lire par id](#lire-une-compétence-par-son-identifiant) · [Lire par code](#lire-une-compétence-par-son-code)
  - [Créer](#créer-une-compétence) · [Modifier](#modifier-une-compétence) · [Publier](#publier-une-compétence) · [Déprécier](#déprécier-une-compétence) · [Supprimer un brouillon](#supprimer-un-brouillon)
- [Catégories](#catégories)
  - [Arbre](#lire-larbre-des-catégories) · [Lire](#lire-une-catégorie) · [Créer](#créer-une-catégorie) · [Modifier](#modifier-une-catégorie) · [Supprimer](#supprimer-une-catégorie)
- [Listes de référence](#listes-de-référence)
- [Supervision](#supervision)
- [Erreurs](#erreurs)

## Conventions

| Sujet | Règle |
|---|---|
| URL de base | Production : `https://easy-api-319m.onrender.com`. Local : `http://localhost:8080`. |
| Format | JSON en UTF-8. Les requêtes avec un corps doivent envoyer `Content-Type: application/json`. |
| Authentification | Aucune pour l'instant (voir les limites dans le [README](../README.md#limites-connues)). |
| Identifiants | `id` : entier technique, propre à chaque environnement. `code` : identifiant fonctionnel stable, à privilégier. |
| Codes | Insensibles à la casse en entrée (`spring_boot` = `SPRING_BOOT`), toujours renvoyés en majuscules. |
| Dates | ISO 8601 en UTC, par exemple `2026-11-27T12:16:55.173565Z`. |
| Champs nuls | Un champ facultatif sans valeur est renvoyé avec `null` (jamais omis). Les listes vides sont `[]`. |
| Création | Réponse `201 Created`, corps = ressource créée, en-tête `Location` = URL de la ressource. |
| Écriture | `PUT` remplace la ressource entière : un champ facultatif absent est vidé. |
| Erreurs | `application/problem+json` (RFC 9457), voir [Erreurs](#erreurs). |

Les exemples utilisent `curl` et la variable `API` :

```bash
API=https://easy-api-319m.onrender.com
```

---

## Compétences

### Rechercher des compétences

`GET /api/skills`

Liste paginée et filtrable. Tous les paramètres sont facultatifs et se combinent (ET logique).

| Paramètre | Type | Description |
|---|---|---|
| `type` | `HARD_SKILL` \| `SOFT_SKILL` \| `LANGUAGE` \| `TOOL` | Type de compétence. |
| `status` | `DRAFT` \| `ACTIVE` \| `DEPRECATED` | Statut. **Sans ce filtre, la liste inclut brouillons et compétences dépréciées.** |
| `categoryId` | entier | Catégorie. **Inclut toutes ses sous-catégories**, à n'importe quelle profondeur. |
| `tag` | texte | Un mot-clé, correspondance exacte et insensible à la casse. Un seul tag par requête. |
| `q` | texte | Recherche « contient » dans le nom, le code et les synonymes, insensible à la casse et aux accents (`equipe` trouve « équipe », `œ` équivaut à `oe`). |
| `page` | entier ≥ 0 | Numéro de page, défaut `0`. |
| `size` | entier 1 à 100 | Taille de page, défaut `20`. Une valeur supérieure à 100 est ramenée à 100. |
| `sort` | `champ,asc\|desc` | Tri, défaut `name,asc`. Répétable : `sort=type,asc&sort=name,asc`. Champs : `id`, `code`, `name`, `type`, `status`, `createdAt`, `updatedAt`. |

Exemples :

```bash
# Compétences actives d'informatique (catégorie 1 et ses sous-catégories) liées au DevOps
curl "$API/api/skills?status=ACTIVE&categoryId=1&tag=devops"

# Recherche par synonyme
curl "$API/api/skills?q=k8s"

# Langues, triées par nom décroissant, 5 par page
curl "$API/api/skills?type=LANGUAGE&sort=name,desc&size=5"
```

Réponse `200` (niveaux tronqués pour la lisibilité) :

```json
{
  "content": [
    {
      "id": 7,
      "code": "ANGLAIS",
      "name": "Anglais",
      "description": "Compréhension et expression en anglais.",
      "type": "LANGUAGE",
      "status": "ACTIVE",
      "category": { "id": 4, "code": "LANGUES", "name": "Langues" },
      "aliases": ["English"],
      "tags": ["international"],
      "levels": [
        { "level": 1, "label": "Non maîtrisé", "description": "Aucune pratique, ou niveau A1." },
        "… niveaux 2 à 4 …"
      ],
      "createdAt": "2026-11-27T12:16:55.173565Z",
      "updatedAt": "2026-11-27T12:16:55.173565Z"
    }
  ],
  "page": { "size": 1, "number": 0, "totalElements": 2, "totalPages": 2 }
}
```

Erreurs : `400` (valeur de `type` ou `status` inconnue, tri non autorisé, paramètre non numérique),
`404` (catégorie `categoryId` inexistante).

Pour parcourir tout le référentiel, demandez `size=100` et incrémentez `page` jusqu'à `page.totalPages - 1`.

### Lire une compétence par son identifiant

`GET /api/skills/{id}`

```bash
curl "$API/api/skills/20"
```

`200` : la compétence ([format complet](MODELE_DE_DONNEES.md#skill-compétence)), quel que soit son statut.
`400` : identifiant non numérique. `404` : `Skill 20 not found`.

### Lire une compétence par son code

`GET /api/skills/code/{code}`

Méthode recommandée pour retrouver une compétence stockée par l'application consommatrice. Le code est
insensible à la casse.

```bash
curl "$API/api/skills/code/SPRING_BOOT"
```

`200` : la compétence, quel que soit son statut. `404` : `Skill with code SPRING_BOOT not found`.

### Créer une compétence

`POST /api/skills`

La compétence est créée en **brouillon** (`DRAFT`) ; publiez-la ensuite avec `activate`.

```bash
curl -i -X POST "$API/api/skills" -H 'Content-Type: application/json' -d '{
  "code": "TERRAFORM",
  "name": "Terraform",
  "description": "Infrastructure as code.",
  "type": "TOOL",
  "categoryId": 6,
  "aliases": ["TF"],
  "tags": ["devops", "cloud"],
  "levelDescriptions": [
    { "level": 3, "description": "Écrit et maintient seul des modules réutilisables." },
    { "level": 4, "description": "Conçoit l'organisation de l'infrastructure de plusieurs équipes." }
  ]
}'
```

| Champ | Obligatoire | Règles |
|---|---|---|
| `code` | oui | 64 caractères max, `[A-Za-z0-9_]`, unique, mis en majuscules |
| `name` | oui | 255 caractères max |
| `description` | non | 2000 caractères max |
| `type` | oui | Voir `GET /api/skill-types` |
| `categoryId` | oui | Catégorie existante |
| `aliases` | non | 20 max, 100 caractères chacun |
| `tags` | non | 20 max, 50 caractères chacun, mis en minuscules |
| `levelDescriptions` | non | 4 max, un par niveau de 1 à 4, 1000 caractères chacun |

Réponse `201 Created`, avec `Location: https://easy-api-319m.onrender.com/api/skills/{id}` et la compétence
créée (`"status": "DRAFT"`, les niveaux 1 et 2 portant la description générique).

Erreurs : `400` (champ invalide, niveau en double ou hors 1-4), `404` (catégorie inconnue),
`409` (`Skill code TERRAFORM already exists`).

### Modifier une compétence

`PUT /api/skills/{id}`

Remplacement complet : envoyez le même corps qu'à la création, avec **le même `code`**. Un champ facultatif
absent est vidé (omettre `aliases` supprime tous les synonymes). Le statut n'est pas modifiable ici.

```bash
curl -X PUT "$API/api/skills/42" -H 'Content-Type: application/json' -d '{
  "code": "TERRAFORM", "name": "Terraform (IaC)", "type": "TOOL", "categoryId": 6, "tags": ["devops"]
}'
```

`200` : la compétence modifiée. `400` : champ invalide. `404` : compétence ou catégorie inconnue.
`409` : `Skill code TERRAFORM cannot be changed` si le code envoyé diffère.

### Publier une compétence

`POST /api/skills/{id}/activate` (sans corps)

Passe la compétence en `ACTIVE`. Sans effet si elle l'est déjà.

`200` : la compétence. `404` : introuvable.
`409` : `Skill TERRAFORM is deprecated and cannot be activated again`.

### Déprécier une compétence

`POST /api/skills/{id}/deprecate` (sans corps)

Passe la compétence en `DEPRECATED`, **définitivement**. Elle reste lisible par id et par code, et apparaît
toujours dans la liste sans filtre `status`.

`200` : la compétence. `404` : introuvable.

### Supprimer un brouillon

`DELETE /api/skills/{id}`

Seule une compétence `DRAFT` peut être supprimée.

`204` : supprimée. `404` : introuvable.
`409` : `Skill TERRAFORM has been published: deprecate it instead of deleting it`.

---

## Catégories

### Lire l'arbre des catégories

`GET /api/categories`

Toutes les catégories en une réponse, sous forme d'arbre. Chaque niveau est trié par nom.

```json
[
  { "id": 2, "code": "GESTION_PROJET", "name": "Gestion de projet",
    "description": "Méthodes et outils d'organisation et de pilotage de projet.", "children": [] },
  { "id": 1, "code": "INFORMATIQUE", "name": "Informatique",
    "description": "Compétences techniques liées au développement logiciel et aux systèmes.",
    "children": [
      { "id": 5, "code": "DESIGN", "name": "Design UX/UI", "description": "…", "children": [] },
      { "id": 9, "code": "DEV_BACKEND", "name": "Développement backend", "description": "…", "children": [] }
    ] }
]
```

### Lire une catégorie

`GET /api/categories/{id}`

```json
{ "id": 9, "code": "DEV_BACKEND", "name": "Développement backend",
  "description": "Langages, frameworks et API côté serveur.", "parentId": 1 }
```

`404` : `Category 99 not found`.

### Créer une catégorie

`POST /api/categories`

```bash
curl -i -X POST "$API/api/categories" -H 'Content-Type: application/json' -d '{
  "code": "SECURITE", "name": "Sécurité", "description": "Sécurité applicative et des systèmes.", "parentId": 1
}'
```

Sans `parentId`, la catégorie est une racine. `201` avec `Location`.
`400` : champ invalide. `404` : parent inconnu. `409` : `Category code SECURITE already exists`.

### Modifier une catégorie

`PUT /api/categories/{id}`

Remplacement complet, `code` identique. Changer `parentId` déplace la catégorie avec tout son contenu.

`200` : la catégorie. `400` : déplacement qui créerait une boucle
(`Category 5 is a sub-category of 1 and cannot become its parent`) ou catégorie parente d'elle-même.
`404` : catégorie ou parent inconnu. `409` : code modifié.

### Supprimer une catégorie

`DELETE /api/categories/{id}`

Uniquement une catégorie vide. `204` : supprimée. `404` : introuvable.
`409` : `Category 1 has sub-categories` ou `Category 4 is still used by skills` (y compris par des compétences
dépréciées).

---

## Listes de référence

Valeurs fermées avec leurs libellés français, pour remplir les filtres et formulaires. Elles ne changent qu'avec
une nouvelle version de l'API : vous pouvez les mettre en cache longtemps.

| Endpoint | Réponse |
|---|---|
| `GET /api/levels` | `[{ "level": 1, "label": "Non maîtrisé", "description": "Aucune pratique de la compétence." }, … jusqu'à 4]` |
| `GET /api/skill-types` | `[{ "code": "HARD_SKILL", "label": "Compétence technique" }, { "code": "SOFT_SKILL", "label": "Savoir-être" }, { "code": "LANGUAGE", "label": "Langue" }, { "code": "TOOL", "label": "Outil ou logiciel" }]` |
| `GET /api/skill-statuses` | `[{ "code": "DRAFT", "label": "Brouillon" }, { "code": "ACTIVE", "label": "Active" }, { "code": "DEPRECATED", "label": "Dépréciée" }]` |

---

## Supervision

| Endpoint | Usage |
|---|---|
| `GET /` | Interface web d'administration du référentiel. |
| `GET /actuator/health` | `{"status":"UP"}` quand l'API et sa base répondent. Utile pour réveiller le service (voir le [guide d'intégration](GUIDE_INTEGRATION.md#démarrage-à-froid)). |
| `GET /swagger-ui.html` | Documentation interactive. |
| `GET /v3/api-docs` | Spécification OpenAPI 3.1 en JSON. |

---

## Erreurs

Format commun (RFC 9457), type de contenu `application/problem+json` :

```json
{ "type": "about:blank", "title": "Not Found", "status": 404, "detail": "Skill 999 not found", "instance": "/api/skills/999" }
```

| Code | Quand | Exemples de `detail` |
|---|---|---|
| `400 Bad Request` | Corps ou paramètre invalide | `Validation failed` (avec `errors` par champ), `Failed to convert 'type' with value: 'FOO'`, `Cannot sort by 'foo'. Sortable properties: …`, `Level 3 is described more than once`, `Failed to read request` (JSON illisible) |
| `404 Not Found` | Ressource ou ressource référencée absente | `Skill 999 not found`, `Skill with code FOO not found`, `Category 99 not found` |
| `405 Method Not Allowed` | Méthode HTTP non prise en charge | `PATCH` sur une compétence |
| `409 Conflict` | Opération incompatible avec l'état des données | code déjà pris, code modifié, suppression d'une compétence publiée ou d'une catégorie utilisée, réactivation d'une compétence dépréciée |
| `415 Unsupported Media Type` | Corps envoyé sans `Content-Type: application/json` | |
| `500 Internal Server Error` | Erreur inattendue : à signaler à l'équipe de l'API | |

Exemple de `400` de validation :

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/skills",
  "errors": {
    "code": "must match \"[A-Za-z0-9_]+\"",
    "name": "must not be blank",
    "type": "must not be null",
    "categoryId": "must not be null"
  }
}
```

Les messages sont en anglais et peuvent évoluer : basez votre logique sur le **code HTTP**, pas sur le texte.

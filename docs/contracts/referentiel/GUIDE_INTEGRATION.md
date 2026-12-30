# Guide d'intégration

Ce guide s'adresse à l'équipe de l'application consommatrice : celle qui évalue les compétences des personnes
par rapport aux besoins des projets. Il explique comment s'appuyer sur le référentiel, avec des exemples de code.

- [Le partage des rôles](#le-partage-des-rôles)
- [Ce qu'il faut stocker de votre côté](#ce-quil-faut-stocker-de-votre-côté)
- [Parcours types](#parcours-types)
- [Comparer un profil aux besoins d'un projet](#comparer-un-profil-aux-besoins-dun-projet)
- [Mise en cache](#mise-en-cache)
- [Démarrage à froid](#démarrage-à-froid)
- [Gérer les erreurs](#gérer-les-erreurs)
- [Générer un client typé](#générer-un-client-typé)
- [Questions fréquentes](#questions-fréquentes)

## Le partage des rôles

| easy-api (le référentiel) | Votre application |
|---|---|
| Liste des compétences, types, catégories | Personnes, projets, équipes |
| Échelle de maîtrise de 1 à 4 et sa signification | Évaluations : « telle personne a le niveau N sur telle compétence » |
| Cycle de vie des compétences (brouillon, active, dépréciée) | Besoins : « tel projet requiert le niveau N sur telle compétence » |
| Recherche et filtres sur les compétences | Calcul des écarts, matching, tableaux de bord |

L'API ne connaît ni vos personnes ni vos projets. Le lien entre les deux mondes est la paire
**(code de compétence, niveau de 1 à 4)**.

## Ce qu'il faut stocker de votre côté

```sql
-- Exemple de schéma côté application consommatrice
CREATE TABLE person_skill (
    person_id   BIGINT      NOT NULL REFERENCES person (id),
    skill_code  VARCHAR(64) NOT NULL,              -- code easy-api, ex. 'SPRING_BOOT'
    level       SMALLINT    NOT NULL CHECK (level BETWEEN 1 AND 4),
    assessed_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (person_id, skill_code)
);

CREATE TABLE project_requirement (
    project_id     BIGINT      NOT NULL REFERENCES project (id),
    skill_code     VARCHAR(64) NOT NULL,
    required_level SMALLINT    NOT NULL CHECK (required_level BETWEEN 1 AND 4),
    PRIMARY KEY (project_id, skill_code)
);
```

Les règles importantes :

1. **Stockez le `code`, pas l'`id`.** Le code est unique, ne change jamais et est identique dans tous les
   environnements. L'`id` est technique : il diffère entre la base locale, une recette et la production.
2. **Ne stockez pas le nom ni les descriptions.** Ils peuvent être corrigés dans le référentiel ; relisez-les
   depuis l'API (avec un cache) au moment de l'affichage.
3. **Stockez le niveau comme un entier de 1 à 4.** Les libellés (« Autonome ») et descriptions viennent de l'API.
4. **Une compétence ne disparaît jamais une fois publiée.** Une référence vers un code publié reste toujours
   lisible avec `GET /api/skills/code/{code}`, même si la compétence est dépréciée.

## Parcours types

### Afficher la liste des compétences à évaluer

Proposez uniquement les compétences actives :

```http
GET /api/skills?status=ACTIVE&size=100&sort=name,asc
```

Avec des filtres pour l'interface : `type`, `categoryId` (inclut les sous-catégories), `tag`, et `q` pour une
recherche dans le nom, le code et les synonymes (`q=k8s` trouve Kubernetes).

### Construire un sélecteur par catégorie

```http
GET /api/categories
```

renvoie tout l'arbre en une requête. Quand l'utilisateur choisit un nœud, demandez
`GET /api/skills?status=ACTIVE&categoryId={id}` : les compétences des sous-catégories sont incluses.

### Évaluer une personne

1. Affichez la compétence (`GET /api/skills/code/{code}`) avec ses 4 `levels`.
2. L'évaluateur choisit un niveau en lisant les descriptions : elles sont propres à la compétence quand elle en
   définit (ex. Anglais 3 = « Réunions et écrits professionnels sans difficulté (B2) »), génériques sinon.
3. Enregistrez `(person_id, skill_code, level)` dans votre base.

### Afficher une évaluation existante

Relisez la compétence par son code. Si son `status` est `DEPRECATED`, affichez-la quand même mais signalez-la
(par exemple grisée, avec la mention « compétence retirée du référentiel ») et ne la proposez plus pour de
nouvelles évaluations.

## Comparer un profil aux besoins d'un projet

Le calcul se fait dans votre application. Une approche simple :

- pour chaque compétence requise, `écart = max(0, niveau requis − niveau de la personne)` ;
- une compétence non évaluée compte comme niveau 1 (non maîtrisé) ;
- la couverture est la part des compétences requises pour lesquelles l'écart est nul.

Exemple en TypeScript, avec les libellés lus dans l'API :

```ts
const API = "https://easy-api-319m.onrender.com";

type Level = { level: number; label: string; description: string };
type Skill = { code: string; name: string; status: "DRAFT" | "ACTIVE" | "DEPRECATED"; levels: Level[] };

async function getSkill(code: string): Promise<Skill> {
  const res = await fetch(`${API}/api/skills/code/${encodeURIComponent(code)}`);
  if (!res.ok) throw new Error(`easy-api ${res.status} pour ${code}`);
  return res.json();
}

/** requirements et profile : code de compétence -> niveau (1 à 4). */
async function compare(requirements: Map<string, number>, profile: Map<string, number>) {
  const lines = await Promise.all([...requirements].map(async ([code, required]) => {
    const skill = await getSkill(code);
    const actual = profile.get(code) ?? 1;
    return {
      code,
      name: skill.name,
      required: skill.levels[required - 1].label,
      actual: skill.levels[actual - 1].label,
      gap: Math.max(0, required - actual),
      deprecated: skill.status === "DEPRECATED",
    };
  }));
  const coverage = lines.filter(l => l.gap === 0).length / Math.max(1, lines.length);
  return { coverage, lines };
}

// compare(new Map([["SPRING_BOOT", 3], ["ANGLAIS", 3]]), new Map([["SPRING_BOOT", 4], ["ANGLAIS", 2]]))
// -> coverage 0.5 : Spring Boot couvert, Anglais avec un écart de 1 (Notions au lieu d'Autonome)
```

En production, évitez un appel par compétence : chargez le référentiel une fois et gardez-le en cache
(voir ci-dessous).

## Mise en cache

Le référentiel change peu. Recommandations :

| Données | Endpoint | Durée de cache conseillée |
|---|---|---|
| Échelle, types, statuts | `/api/levels`, `/api/skill-types`, `/api/skill-statuses` | Au démarrage de votre application, ou 24 h |
| Arbre des catégories | `/api/categories` | 1 h |
| Compétences | `/api/skills?size=100&page=…` | 5 à 15 min, plus une relecture par code en cas de code inconnu du cache |

Charger tout le référentiel :

```ts
async function loadAllSkills(): Promise<Skill[]> {
  const all: Skill[] = [];
  for (let page = 0; ; page++) {
    const res = await fetch(`${API}/api/skills?size=100&page=${page}&sort=code,asc`);
    const body = await res.json();
    all.push(...body.content);
    if (page >= body.page.totalPages - 1) return all;
  }
}
```

L'API n'envoie pas d'en-têtes de cache HTTP (`ETag`, `Cache-Control`) : le cache est à gérer dans votre
application.

## Démarrage à froid

L'API est hébergée sur l'offre gratuite de Render : le service **s'endort après 15 minutes sans requête**.
La requête suivante le réveille et peut prendre **30 à 60 secondes**.

- Configurez un délai d'attente d'au moins 60 secondes sur vos appels, ou réessayez une fois après un échec.
- Vous pouvez réveiller l'API à l'avance, par exemple au démarrage de votre application ou à l'ouverture d'une
  page : `GET /actuator/health`.
- Une fois réveillée, l'API répond en quelques dizaines de millisecondes.

## Gérer les erreurs

Toutes les erreurs suivent la RFC 9457 (`application/problem+json`). Basez-vous sur le code HTTP :

| Code | Signification | Réaction conseillée |
|---|---|---|
| 400 | Requête invalide | Bug côté appelant : journaliser `detail` et `errors` |
| 404 | Compétence ou catégorie inconnue | Pour un code stocké chez vous, cela ne devrait pas arriver sauf erreur de saisie ou changement d'environnement |
| 409 | Conflit (code déjà pris, suppression interdite…) | Afficher un message métier |
| 5xx, délai dépassé | Problème côté API ou réveil en cours | Réessayer une fois, puis afficher les données en cache |

```ts
const res = await fetch(`${API}/api/skills/code/${code}`);
if (!res.ok) {
  const problem = await res.json();           // { title, status, detail, errors? }
  console.warn(`easy-api ${problem.status}: ${problem.detail}`);
}
```

## Générer un client typé

La spécification OpenAPI 3.1 est publiée par l'API :

```bash
curl -o openapi.json https://easy-api-319m.onrender.com/v3/api-docs
```

Elle peut être importée dans Postman, Insomnia ou Bruno, ou servir à générer un client :

```bash
# Client TypeScript (fetch)
npx @openapitools/openapi-generator-cli generate -i openapi.json -g typescript-fetch -o src/easy-api

# Types TypeScript seuls
npx openapi-typescript openapi.json -o src/easy-api.d.ts
```

Le fichier [`requetes.http`](requetes.http) contient des requêtes prêtes à l'emploi pour l'extension
REST Client de VS Code ou le client HTTP d'IntelliJ.

## Questions fréquentes

**Peut-on appeler l'API directement depuis un navigateur (front-end) ?**
Pas encore : l'API n'autorise pas les appels d'une autre origine (CORS). Appelez-la depuis votre back-end, ou
demandez à l'équipe de l'API d'autoriser l'origine de votre front-end.

**Faut-il une clé d'API ?**
Non, pour l'instant l'API est ouverte. Les endpoints d'écriture (création, modification, cycle de vie) sont
réservés à l'administration du référentiel, qui dispose aussi d'une interface web à la racine de l'API :
votre application n'a normalement besoin que des `GET`.

**Comment récupérer plusieurs compétences par leurs codes en une requête ?**
Il n'y a pas d'endpoint dédié. Chargez le référentiel en cache (moins de 100 compétences = une seule requête) ou
appelez `GET /api/skills/code/{code}` pour chaque code.

**La recherche `q` ignore-t-elle les accents ?**
Oui : `q=developpement` trouve « Développement », et la casse est ignorée aussi. Elle cherche dans le nom, le
code et les synonymes, pas dans la description ni les tags.

**Un niveau 0 ou « non évalué » existe-t-il ?**
Non. L'échelle va de 1 (non maîtrisé) à 4 (expert). « Non évalué » est une absence de donnée dans votre
application ; c'est à vous de décider comment la traiter (par exemple comme un niveau 1 dans un calcul d'écart).

**Que se passe-t-il si une compétence est renommée ?**
Son code ne change pas : vos données restent valides, et le nouveau nom s'affiche à la prochaine lecture.

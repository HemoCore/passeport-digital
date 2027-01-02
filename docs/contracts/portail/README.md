# Contrat de l'API du Portail

Fichier : [`openapi.yaml`](openapi.yaml) — OpenAPI 3.1. Ticket : [BSF-64](https://bschool.atlassian.net/browse/BSF-64).

> **v0.2.** La v0.1 a été approuvée par le Passeport le 23/12/2026 ; la v0.2 ajoute deux champs facultatifs au projet, `startDate` et `endDate`. Les routes ne sont pas encore codées.

## Ce que contient le contrat

Uniquement les lectures dont le Passeport a besoin, avec le jeton de l'utilisateur connecté :

| Besoin | Route |
|---|---|
| Projets d'un alternant, en cours et passés | `GET /api/v1/projects?memberId={userId}` |
| Fiche d'un projet | `GET /api/v1/projects/{id}` |
| Équipe, avec son historique | `GET /api/v1/projects/{id}/team` |
| Compétences ciblées | `GET /api/v1/projects/{id}/expected-skills` |
| Livrables validés et contributeurs | `GET /api/v1/projects/{id}/deliverables?status=VALIDE` |

Les droits de chaque route, les pièges à connaître (`removedAt`, contributeurs) et les points ouverts sont dans `info.description`.

## Développer avant que l'API existe : le serveur bouchon

```bash
npx @redocly/cli lint portail/openapi.yaml
npx @stoplight/prism-cli mock portail/openapi.yaml -p 4011
```

Port `4011`, pour tourner en même temps que le bouchon de `bsf-auth` (`4010`). Le bouchon vérifie seulement la **présence** de l'en-tête `Authorization` : n'importe quelle valeur convient.

```bash
B=http://127.0.0.1:4011/api/v1
curl -s -H "Authorization: Bearer test" "$B/projects?memberId=0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c"
curl -s -H "Authorization: Bearer test" "$B/projects/8f2b6c1d-3a4e-4d5f-9b7a-1c2d3e4f5a6b/deliverables?status=VALIDE"
```

```powershell
$B = "http://127.0.0.1:4011/api/v1"; $h = @{ Authorization = "Bearer test" }
Invoke-RestMethod "$B/projects?memberId=0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c" -Headers $h
```

**Le bouchon ne regarde pas l'identifiant demandé** : il renvoie le premier exemple de la route. Pour en obtenir un autre, ou simuler une erreur, ajoutez l'en-tête `Prefer` :

| En-tête | Route | Réponse |
|---|---|---|
| `Prefer: example=projetEnCours` | `/projects/{id}` | le projet en cours |
| `Prefer: example=equipeProjetEnCours` | `/team` | son équipe |
| `Prefer: example=competencesProjetEnCours` | `/expected-skills` | ses compétences |
| `Prefer: example=aucunLivrableValide` | `/deliverables` | tableau vide |
| `Prefer: example=aucunProjet` | `/projects` | page vide |
| `Prefer: code=403` (ou `404`) | toutes, sauf `404` sur `/projects` | l'erreur correspondante |

## Données

Toutes fictives. Les personnes sont celles de [`auth/README.md`](../auth/README.md), avec les mêmes UUID.

| UUID | Projet | Statut | Équipe |
|---|---|---|---|
| `8f2b6c1d-3a4e-4d5f-9b7a-1c2d3e4f5a6b` | Suivi des prêts de matériel | `TERMINE` | Alice, et Hugo jusqu'au 30/10 |
| `a4d7e9f0-5b6c-4e8d-8a1b-2f3e4d5c6b7a` | Réservation des salles de révision | `EN_COURS` | Hugo, Alice |

Deux livrables validés sur le premier projet : Hugo est contributeur du premier seulement, le second ayant été déposé après son départ.

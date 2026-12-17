# Conception du Passeport Digital

## Documents de référence

| Document | Contenu |
|---|---|
| Cahier des charges et cadrage | Besoins, règles métier, parcours, architecture |
| MCD, MLD et dictionnaire de données | Les 6 tables du Passeport et les données lues par API |
| Maquettes Figma | https://www.figma.com/design/XgHa3XLQDeIZK3Wz4MUFPX |
| Backlog Jira | https://olfa-laarif.atlassian.net/browse/PDP |

## Base de données du Passeport

PostgreSQL, 6 tables (noms en anglais) :

| Table | Rôle |
|---|---|
| `goal` | Où en est un alternant sur une compétence ciblée (TARGETED, IN_PROGRESS, ACQUIRED) |
| `proof` | Preuve déposée : lien, type, contribution, projet |
| `proof_skill` | Décision par compétence (PENDING, CHANGES_REQUESTED, VALIDATED, REJECTED) |
| `history` | Trace de chaque changement, en ajout seul |
| `notification_preference` | E-mails que chaque utilisateur veut recevoir |
| `email_outbox` | E-mails à envoyer, renvoyés en cas d'échec |

Identifiants en UUID. Les utilisateurs, projets et livrables sont désignés par l'UUID du Portail, les compétences par leur code dans le Référentiel, sans clé étrangère.

## API des autres groupes

| Service | Ce que le Passeport lit | Contrat |
|---|---|---|
| `bsf-auth` | Connexion OIDC (jeton avec `sub`, `email`, `roles`), profils, tuteurs, référents | `bsf-contracts/auth/openapi.yaml` |
| Portail | Projets, participants, compétences ciblées (`skillRefId`, `proofDetails`), livrables | `bsf-contracts/portail/` (à venir) |
| Référentiel | Compétences par code, statut (DRAFT, ACTIVE, DEPRECATED) | Spécification publiée par l'API (`/v3/api-docs`) |

## API du Passeport

À compléter story par story : chaque nouvel endpoint est ajouté ici avant d'être codé.

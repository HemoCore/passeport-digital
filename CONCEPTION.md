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

| Route | Accès | Réponse |
|---|---|---|
| `GET /api/v1/status` | public | État de l'API |
| `GET /api/v1/auth/config` | public | `{ authorizationUrl, tokenUrl, clientId, scope }` : où se connecter. Aucun secret |
| `/api/v1/apprentice/**` | espace alternant | Routes à venir, réservées à `ALTERNANT` |
| `/api/v1/validator/**` | espace validateur | Routes à venir, réservées à `TUTEUR`, `REFERENT_M2I`, `REFERENT_MAALSI` et `RESPONSABLE_PEDAGOGIQUE` |
| `GET /api/v1/me` | tout jeton valide | `{ id, email, roles, space }` ; `space` vaut `APPRENTICE`, `VALIDATOR` ou `null` (pas d'accès au Passeport) |

Toutes les autres routes exigent un jeton valide et un rôle qui ouvre le Passeport (sinon 401 ou 403).

## Rôles et session

**Format des rôles** : le jeton de `bsf-auth` contient les codes sans préfixe (`TUTEUR`), et `CurrentUser.roles()` les garde tels quels. Spring Security reçoit deux sortes de droits :

| Droit | Exemple | Usage |
|---|---|---|
| `ROLE_` + code du rôle | `ROLE_TUTEUR` | Un rôle précis : `@PreAuthorize("hasRole('TUTEUR')")`, le préfixe est ajouté par Spring |
| `SPACE_` + espace | `SPACE_VALIDATOR` | Tout un espace : `@PreAuthorize("hasAuthority('SPACE_VALIDATOR')")` |

**Session dans le navigateur** : les jetons sont gardés dans le `sessionStorage` de l'onglet, et pas seulement en mémoire. Sinon, chaque actualisation de la page repasserait par `bsf-auth`. Ils sont effacés à la déconnexion et à la fermeture de l'onglet, et ne sont jamais mis dans une adresse. En contrepartie, un script malveillant exécuté dans la page pourrait les lire : ne jamais afficher de HTML non contrôlé (`innerHTML`, `bypassSecurityTrust…`).

## Règles des cas d'utilisation

Déroulé validé pour les cas d'utilisation sensibles, à respecter lors de leur développement.

### Retrait d'une preuve

Un alternant peut retirer sa preuve tant qu'aucune décision n'a été prise. Toutes les étapes se font dans **une seule transaction** : si l'une échoue, rien n'est enregistré.

1. **Propriétaire** : la preuve appartient à l'alternant connecté (`proof.apprentice_id` = `sub` du jeton). Sinon : `ACCESS_DENIED` (403).
2. **Aucune décision** : toutes les lignes `proof_skill` de la preuve sont `PENDING` **et** ont `decided_at` vide. Une ligne repassée en `PENDING` après un complément demandé a déjà reçu une décision : la preuve ne peut plus être retirée. Sinon : `PROOF_ALREADY_DECIDED` (422).
3. **Trace** : une ligne `history` avec `object_type = PROOF`, `action = WITHDRAW`, l'auteur (`author_id`, `author_name`) et, dans `previous_data`, le contenu complet de la preuve et de ses compétences. Cette trace garde l'information après la suppression.
4. **Suppression** : les lignes `proof_skill`, puis la preuve (pas de suppression en cascade dans la base).
5. **Objectifs** : le statut des `goal` concernés est recalculé ; il revient à `TARGETED` s'il n'y a plus de ligne en cours.

**Accès simultané** : les lignes `proof_skill` sont verrouillées dès la vérification (`SELECT … FOR UPDATE`), ou la colonne `version` est contrôlée, pour qu'un validateur ne puisse pas décider pendant le retrait. La première action enregistrée l'emporte.

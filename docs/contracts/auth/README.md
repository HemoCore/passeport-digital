# Contrat `bsf-auth`

Fichier : [`openapi.yaml`](openapi.yaml) — OpenAPI 3.1 (D-086). Ticket : [BSF-11](https://bschool.atlassian.net/browse/BSF-11).

> **Brouillon en relecture.** Il ne fait foi qu'après fusion de la pull request, relue par au moins un groupe consommateur.

## Ce que contient le contrat

| Partie | Routes |
|---|---|
| OIDC (normes, non versionnées) | `/.well-known/openid-configuration`, `/.well-known/jwks.json`, `/oauth2/authorize`, `/oauth2/token`, `/connect/logout` |
| Annuaire (lectures pour les autres produits) | `/api/v1/users/{id}`, `/api/v1/users/{id}/roles`, `/api/v1/users/{id}/tutor`, `/api/v1/users/{id}/apprentices`, `/api/v1/users?role=ALTERNANT&programCode=…`, `/api/v1/apprentices?q=…`, `/api/v1/entities`, `/api/v1/programs/{programCode}/referents` |
| Compte | `/api/v1/me/password`, `/api/v1/password-reset`, `/api/v1/password-reset/confirm` |
| Administration | `/api/v1/admin/users`, `/api/v1/admin/users/{id}` |

La forme du jeton, les règles de vérification, les rôles et les droits de chaque route sont décrits dans le fichier lui-même (`info.description` et la description de chaque route).

## Vérifier le contrat

```bash
npx @redocly/cli lint auth/openapi.yaml      # configuration : redocly.yaml à la racine
```

## Développer avant que `bsf-auth` existe : le serveur bouchon

```bash
npx @stoplight/prism-cli mock auth/openapi.yaml -p 4010
```

Le bouchon renvoie les exemples du contrat sur `http://localhost:4010`. Pour obtenir une autre réponse prévue (403, 204…), ajouter l'en-tête `Prefer: code=403`.

Le JWKS du bouchon publie une **clé d'exemple** qui vérifie les jetons d'exemple (`/oauth2/token`, `components.examples.jetonAcces`) : votre code de vérification peut être testé de bout en bout, sans notre service. Le jeton `jetonExpire` doit être refusé. **Cette clé n'est jamais utilisée par `bsf-auth`** ; sa clé privée n'existe plus.

### Tester à la main

- **Dans un navigateur**, seules `/.well-known/openid-configuration` et `/.well-known/jwks.json` répondent : ce sont les seules routes publiques.
- **`/oauth2/authorize`** redirige vers `http://localhost:4201/callback?code=…&state=…`. Si rien n'écoute sur le port 4201, le navigateur affiche « connexion refusée » : c'est normal, la redirection a bien eu lieu. Dans le Passeport, c'est votre page `/callback` qui reçoit le `code`.
- **Les routes `/api/v1/...`** répondent **401** sans en-tête `Authorization` : c'est le contrat. Obtenez d'abord un jeton, puis envoyez-le :

```powershell
$B = "http://127.0.0.1:4010"
$t = (Invoke-RestMethod -Method Post "$B/oauth2/token" -Body @{
  grant_type = "authorization_code"; code = "exemple-code-autorisation"
  redirect_uri = "http://localhost:4201/callback"; client_id = "passeport-dev"
  code_verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk" }).access_token
$h = @{ Authorization = "Bearer $t" }
Invoke-RestMethod "$B/api/v1/users/0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c" -Headers $h
```

```bash
B=http://127.0.0.1:4010
T=$(curl -s -X POST $B/oauth2/token -d grant_type=authorization_code -d code=exemple-code-autorisation \
  -d redirect_uri=http://localhost:4201/callback -d client_id=passeport-dev \
  -d code_verifier=dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk | sed 's/.*"access_token":"\([^"]*\)".*/\1/')
curl -s -H "Authorization: Bearer $T" $B/api/v1/users/0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c
```

Le bouchon vérifie seulement la **présence** de l'en-tête, pas la signature du jeton : c'est à votre code de la vérifier avec le JWKS.

Le bouchon ne contrôle **pas** les droits : il ne distingue pas un référent M2I d'un référent MAALSI. Les cas 401 et 403 se simulent avec `Prefer: code=…`.

## Données

Toutes les données sont fictives (`@exemple.test`, UUID fixes). Utilisateurs d'exemple :

| UUID | Personne | Rôle |
|---|---|---|
| `0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c` | Alice Martin | `ALTERNANT`, M2I |
| `7c3a8d9b-1e0f-4a2b-9c4d-4e5f6a7b8c9d` | Hugo Nguyen | `ALTERNANT`, M2I |
| `1c7a2d3b-5e4f-4a6b-9c7d-8e9f0a1b2c3d` | Bruno Petit | `ALTERNANT`, MAALSI (désactivé) |
| `2d8b3e4c-6f5a-4b7c-8d9e-9f0a1b2c3d4e` | Claire Durand | `TUTEUR` d'Alice |
| `3e9c4f5d-7a6b-4c8d-9e0f-0a1b2c3d4e5f` | David Leroy | `REFERENT_M2I` |
| `5a1e6b7f-9c8d-4e0f-9a2b-2c3d4e5f6a7b` | Fanny Moreau | `RESPONSABLE_PEDAGOGIQUE`, `PORTEUR` |

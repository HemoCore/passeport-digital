# Image du front-end, en deux étapes :
#   1. build   : Node et pnpm construisent l'application Angular (fichiers statiques)
#   2. runtime : Nginx sert ces fichiers et transmet /api/ au back-end
# Versions fixées pour que toute l'équipe ait le même environnement.

# ---- 1. Build ----
FROM node:22.23.3-alpine AS build
WORKDIR /app

# pnpm, dans la version de package.json (champ packageManager)
RUN corepack enable

# package.json et pnpm-lock.yaml d'abord : les dépendances restent en cache tant qu'ils ne changent pas
COPY package.json pnpm-lock.yaml ./
RUN --mount=type=cache,target=/root/.local/share/pnpm/store pnpm install --frozen-lockfile

COPY . .
RUN pnpm build

# ---- 2. Runtime ----
FROM nginx:1.30-alpine

# Le modèle est complété au démarrage avec les variables d'environnement (API_URL)
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/passeport/browser /usr/share/nginx/html

# Adresse du back-end vue depuis le conteneur (nom du service dans docker-compose)
ENV API_URL=http://backend:8080

EXPOSE 80
# Étape 1 : construire le site (fichiers HTML, CSS, JS dans dist/)
FROM node:22-slim AS build
WORKDIR /app
COPY package.json package-lock.json ./
# Connexion lente : on réessaie plus et on attend plus longtemps
RUN npm config set fetch-retries 5 \
 && npm config set fetch-retry-mintimeout 20000 \
 && npm config set fetch-retry-maxtimeout 120000 \
 && npm config set fetch-timeout 600000 \
 && npm ci --no-audit --no-fund --loglevel=error
COPY . .
RUN npm run build

# Étape 2 : servir le site avec Nginx, qui relaie aussi /api vers le serveur
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80

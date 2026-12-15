# Mutuelle-web-
Une continuité du projet de mutuelle web commencé par nous aîné l'an passe dans cadre du cours d'IHM

## Déployer (tout lancer en une commande)

Voir **[DEPLOIEMENT_SIMPLE.md](DEPLOIEMENT_SIMPLE.md)** : `docker compose up -d --build` à la racine, puis ouvrir http://localhost.

## Lancer le projet sur son PC pour développer

Il faut **Docker** (pour le serveur et la base de données) et **Node.js** (pour le site web).

**1. Le serveur et la base de données**
```bash
cd Backend_Mutuelle
docker compose up -d --build
```
Le premier lancement prend quelques minutes. Ensuite, http://localhost:8081/api/hello doit afficher un message : le serveur marche.
Aucun fichier `.env` n'est nécessaire. Pour changer un réglage (un port déjà pris, par exemple), voir `Backend_Mutuelle/.env.example`.

**2. Le site web** (dans un autre terminal)
```bash
cd Frontend_Mutuelle
npm install
npm run dev
```
Ouvrir http://localhost:5173.

**Arrêter :** `docker compose down` dans `Backend_Mutuelle`.
**Repartir d'une base vide :** `docker compose down -v` (efface toutes les données de test).

**Ça ne marche pas ?**
- `port is already allocated` : un autre programme utilise ce port. Copier `.env.example` en `.env` et changer `DB_PORT` ou `SPRING_LOCAL_PORT`. Si vous changez `SPRING_LOCAL_PORT`, mettez la même valeur dans `VITE_BACKEND_PORT` (fichier `Frontend_Mutuelle/.env`).
- Le site s'affiche mais les pages sont vides : vérifier que http://localhost:8081/api/hello répond.

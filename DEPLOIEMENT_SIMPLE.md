# Déployer la Mutuelle ENSPY (version simple)

Une seule commande lance les trois parties du projet :

| Partie | Rôle | Dossier |
|---|---|---|
| **Base de données** (MySQL) | garde les membres, l'épargne, les prêts… | créée automatiquement |
| **Serveur** (Spring Boot) | fait les calculs et applique les règles | `Backend_Mutuelle` |
| **Site** (React) | les écrans que les gens utilisent | `Frontend_Mutuelle` |

Tout tourne dans **Docker**. Rien d'autre à installer : ni Java, ni Node.js, ni MySQL.

---

## 1. Ce qu'il faut sur le PC

- **Git** : pour télécharger le projet.
- **Docker** avec **Docker Compose**.
  - Windows / Mac : installer *Docker Desktop* et le laisser ouvert.
  - Ubuntu :
    ```bash
    sudo apt install docker.io docker-compose-v2
    sudo usermod -aG docker $USER
    ```
    puis se déconnecter et se reconnecter.

Pour vérifier :
```bash
git --version
docker compose version
```

## 2. Télécharger le projet

```bash
git clone https://github.com/mark000-AI/Mutuelle-web-.git
cd Mutuelle-web-
```

(Ou télécharger le ZIP depuis GitHub, le décompresser et ouvrir un terminal dans le dossier.)

## 3. Tout lancer

```bash
docker compose up -d --build
```

Le premier lancement prend **5 à 10 minutes** (téléchargements et construction). Les suivants prennent quelques secondes.

Ouvrir **http://localhost** dans le navigateur.

Au premier démarrage, le serveur crée lui-même toutes les tables et les données de départ. Il n'y a rien à faire dans MySQL.

## 4. Y accéder depuis un autre téléphone ou PC

Les appareils doivent être sur le **même réseau** (même Wi-Fi).

1. Trouver l'adresse IP du PC qui fait tourner le projet :
   - Ubuntu : `hostname -I`
   - Windows : `ipconfig` (ligne « Adresse IPv4 »)
2. Sur l'autre appareil, ouvrir `http://ADRESSE-IP` (exemple : `http://192.168.1.20`).

Si ça ne répond pas, le pare-feu du PC bloque peut-être le port 80. Sur Ubuntu : `sudo ufw allow 80/tcp`.

## 5. Les commandes utiles

Toutes se lancent dans le dossier du projet.

| Je veux… | Commande |
|---|---|
| voir si tout tourne | `docker compose ps` |
| voir les messages du serveur (en cas d'erreur) | `docker compose logs -f api` |
| arrêter | `docker compose down` |
| relancer | `docker compose up -d` |
| installer la dernière version du code | `git pull` puis `docker compose up -d --build` |
| **effacer toutes les données** et repartir de zéro | `docker compose down -v` |

`docker compose down` **garde** les données. Seul `down -v` les efface.

## 6. Sauvegarder les données

Faire une sauvegarde (crée le fichier `sauvegarde.sql`) :
```bash
docker compose exec db sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" mutuelle_db' > sauvegarde.sql
```

Remettre une sauvegarde :
```bash
docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" mutuelle_db' < sauvegarde.sql
```

À faire avant chaque `git pull` important, et régulièrement si de vraies données sont saisies.

## 7. Changer un réglage (facultatif)

Sans rien faire, des valeurs par défaut sont utilisées. Pour les changer :
```bash
cp .env.example .env
```
puis modifier `.env` et relancer `docker compose up -d`.

- **Le port 80 est déjà pris** (erreur `port is already allocated`) : mettre par exemple `WEB_PORT=8090` dans `.env`, puis ouvrir `http://localhost:8090`.
- **Le site sera utilisé par de vraies personnes** :
  - changer `DB_PASSWORD` et `DB_ROOT_PASSWORD` dans `.env` **avant le premier lancement** (après, il faudrait tout effacer avec `down -v` pour que le changement soit pris en compte) ;
  - changer `JWT_SECRET` (la clé qui protège les connexions) : `openssl rand -hex 32` en génère une. Si on la change plus tard, tout le monde doit simplement se reconnecter.

## 8. Ça ne marche pas ?

| Ce que je vois | Quoi faire |
|---|---|
| `Cannot connect to the Docker daemon` | Docker n'est pas lancé. Ouvrir Docker Desktop, ou `sudo systemctl start docker`. |
| `permission denied` avec docker (Ubuntu) | Refaire `sudo usermod -aG docker $USER`, puis se déconnecter et se reconnecter. |
| `port is already allocated` | Changer `WEB_PORT` (voir point 7). |
| Le site s'affiche mais rien ne charge | Le serveur démarre encore (environ 1 minute). Sinon, regarder `docker compose logs api`. |
| Après un `git pull`, le site montre l'ancienne version | Faire `docker compose up -d --build`, puis recharger la page avec Ctrl+Maj+R. |
| Le serveur redémarre en boucle après une mise à jour | Lire `docker compose logs api`. En test seulement : `docker compose down -v`, puis relancer (efface les données). |

---

## Pour les développeurs

Ce fichier sert à **faire tourner** le projet. Pour **modifier le code** et voir les changements tout de suite, suivre plutôt le `README.md` : le serveur se lance dans `Backend_Mutuelle` et le site avec `npm run dev` dans `Frontend_Mutuelle`.

Pour une installation sur un serveur en ligne (nom de domaine, HTTPS), voir `DEPLOIEMENT.md`.

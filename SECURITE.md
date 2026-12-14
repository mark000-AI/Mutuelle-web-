# Connexion au serveur

Le serveur ne répond plus à n'importe qui : il faut être connecté, et chaque rôle n'a accès qu'à ce qui le concerne.
Le site web s'en occupe tout seul. Ce fichier sert surtout à ceux qui appellent le serveur directement (application mobile, Postman, scripts).

1. Se connecter :
   - membre : `POST /api/auth/login-membre`
   - bureau : `POST /api/auth/login-administration`
2. La réponse contient un champ `token` (le jeton de connexion). Le garder.
3. L'envoyer à **chaque** appel suivant, dans l'en-tête : `Authorization: Bearer <token>`
4. Pour la mise à jour en direct : `/api/events/stream?access_token=<token>`

Le jeton dure 12 heures. Après, il faut se reconnecter.

## Réponses du serveur

- **401** : pas de jeton, ou jeton faux ou expiré. Il faut se reconnecter.
- **403** : connecté, mais ce rôle n'a pas le droit (exemple : un membre qui lit la fiche d'un autre).

## Qui peut faire quoi

- **Membre** : seulement ses propres données et ses propres demandes.
- **Secrétaire général** : membres, paramètres, exercices, avis SG sur les sorties, pénalités.
- **Trésorier** : validation des versements, des sorties et des remboursements.
- **Président, commissaire aux comptes** : lecture seulement.

Restent ouverts sans connexion : la connexion elle-même, `/api/hello` et la documentation Swagger.

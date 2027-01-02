# Guide de déploiement

La même configuration Docker sert en local et sur un serveur : seules les valeurs du `.env` changent.

| Conteneur | Rôle | Accessible de l'extérieur |
|---|---|---|
| `caddy` | HTTPS, certificats, transmission à l'application | oui, ports 80 et 443 |
| `app` | écrans et API | non |
| `db` | PostgreSQL | non, et sans accès à Internet |
| `sauvegarde` | copie quotidienne de la base | non |

`/api`, Swagger et la vérification de santé répondent 404 à l'extérieur.

## Mettre en ligne

1. Sur le serveur : Docker et Docker Compose installés, ports 80 et 443 ouverts.
2. Faire pointer le nom de domaine vers l'adresse IP du serveur, **avant** le démarrage : Caddy en a besoin pour obtenir le certificat.
3. Récupérer le projet, puis créer le `.env` :

   ```bash
   cp .env.example .env
   chmod 600 .env
   ```

4. Remplir le `.env` : `DOMAINE` avec le vrai domaine, et des secrets différents de ceux du poste de développement.
5. Décider des données de démonstration. Elles sont chargées par défaut. Pour une base vide, décommenter `FLYWAY_LOCATIONS` avant le premier démarrage et ne plus changer cette valeur ensuite.
6. Démarrer et vérifier que les quatre conteneurs sont `healthy` :

   ```bash
   docker compose up -d --build
   docker compose ps
   ```

`DB_PASSWORD` et `ADMIN_MOT_DE_PASSE` ne servent qu'à la création de la base et du compte : les modifier ensuite dans le `.env` ne change pas les mots de passe existants. Un `DB_PASSWORD` différent de celui de la base empêche même l'application de s'y connecter.

## Sauvegardes

Une sauvegarde est faite au démarrage, puis chaque jour, dans le dossier `sauvegardes/`. Elles sont gardées 14 jours (`SAUVEGARDE_JOURS`). Sans sauvegarde depuis 25 heures, le conteneur `sauvegarde` passe en `unhealthy`.

Ces fichiers contiennent des données personnelles et restent sur le serveur : **les copier régulièrement sur une autre machine**, sinon une panne de disque ferait tout perdre. Sous Linux, ils appartiennent à `root` : la copie demande `sudo`.

Sauvegarder tout de suite :

```bash
docker compose exec sauvegarde sh /scripts/sauvegarder.sh
```

## Restaurer

```bash
docker compose stop app
docker compose exec sauvegarde sh /scripts/restaurer.sh agripartage-AAAAMMJJ-HHMMSS.dump
docker compose start app
```

Pour restaurer un fichier rapporté d'une autre machine, le copier dans `sauvegardes/` sans conserver sa date d'origine (pas de `cp -p`) : la purge le supprimerait s'il a plus de 14 jours.

La restauration refuse de démarrer si l'application tourne encore. Elle sauvegarde d'abord l'état actuel, et en cas d'erreur la base reste inchangée.

## Mettre à jour

Faire une sauvegarde, récupérer la nouvelle version, puis :

```bash
docker compose up -d --build
docker compose up -d --force-recreate caddy
```

La seconde commande applique un éventuel changement du `Caddyfile`, que Docker Compose ne détecte pas seul. Les migrations de la base s'appliquent au démarrage. Passer à une version majeure de PostgreSQL (16 → 17) demande une sauvegarde et une restauration : ne pas changer seulement le numéro de l'image.

## En cas de problème

```bash
docker compose ps
docker compose logs --tail 100 app
```

Un conteneur qui s'arrête tout seul est relancé. Un conteneur `unhealthy` ne l'est pas : il faut lire ses journaux.

`docker compose down` garde les données. **`docker compose down -v` efface la base.**

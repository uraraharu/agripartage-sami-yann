# AgriPartage

Application de gestion du matériel agricole partagé d'une **CUMA** (*Coopérative d'Utilisation de Matériel Agricole*), réalisée dans le cadre du **BTS SIO SLAM 2** par **Sami** ([@SLONG3RAS](https://github.com/SLONG3RAS)) et **Yann** ([@uraraharu](https://github.com/uraraharu)).

Le projet couvre la modélisation métier, une **API REST** complète (Lot 1), et prépare l'interface web Thymeleaf (Lot 2), la sécurité (Lot 3) et la mise en production (Lot 4).

---

## Périmètre fonctionnel

- **Adhérents** : gestion des exploitations (`Exploitation`, forme juridique, parts sociales) et de leurs associés (`Personne`), avec désignation d'un représentant unique destinataire des factures.
- **Parc matériel et tarifs** : catégories et unités de facturation (`Categorie`, `UniteFacturation`), historisation annuelle des tarifs (`Tarif`), spécialisation des matériels (`Materiel` → `Automoteur` / `OutilAttele`) et suivi du responsable bénévole.
- **Réservations et bons de travail** : demandes de réservation (`Reservation`), confirmation par le responsable avec contrôle de non-chevauchement, saisie des bons de travail (`BonTravail`) avec relevés de compteurs et affectation éventuelle d'un chauffeur salarié.
- **Salariés et atelier** : gestion des salariés (`Salarie`, `Poste`, `TauxHoraire` annuel), catalogue des pièces et suivi du stock (`Piece`), fiches d'atelier (`Intervention`, entretien préventif, réparation de panne ou après casse rattachée à un bon et à une franchise) et pièces consommées (`UtilisationPiece`, prix figé au jour de l'intervention).
- **Facturation** : regroupement mensuel par exploitation (`Facture`), prise en compte des tarifs et taux de l'année du bon, ajout des franchises de casse, calcul HT / TVA (20 %) / TTC, échéance à 30 jours et suivi des paiements.

---

## Stack technique et architecture

- **Langage & framework** : Java 21, Spring Boot 3.5.8 (`spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-thymeleaf`).
- **Bases de données** : PostgreSQL 16 (exécution / Docker), H2 en mémoire (tests automatisés).
- **API & tests** : SpringDoc OpenAPI / Swagger UI, JUnit 5, AssertJ, Mockito, Maven.

Le code est séparé en deux couches sous `src/main/java/fr/lns/agripartage/`, chacune organisée en **MVC par feature** :

- **`api/`** : modèle et API REST (`exploitation`, `personne`, `categorie`, `materiel`, `salarie`, `piece`, `reservation`, `bontravail`, `intervention`, `facture`, plus `commun` pour les exceptions et la gestion centralisée des erreurs REST). Chaque feature regroupe ses entités JPA (porteuses des invariants et règles métier), son DTO `record`, son `Repository`, son `Service` et son `Controller` REST sous `/api/...`.
- **`web/`** : interface Thymeleaf, cliente HTTP de l'API (jamais d'accès direct aux services). `web/commun` fournit le client commun, la traduction des erreurs de l'API et la mise en page ; l'URL de l'API se règle avec la variable d'environnement `API_URL` (par défaut `http://localhost:8080`).

### Justification du choix de la stratégie `@Inheritance`

Dans notre document on nous indique que les deux familles de matériel héritent d'une classe abstraite,
elle n'a donc pas vocation a être instanciée seule ce qui reflète notre modèle métier.
On utilisera donc la stratégie `@Inheritance` `"JOINED"` pour assurer l'intégrité des factures
et éviter les colonnes nulles.

---

## Lancer le projet en local

### Prérequis

- **Java 21** et **Maven** (ou **Docker** + **Docker Compose**).

### Configuration

Copier le fichier d'exemple, puis remplir les valeurs vides :

```bash
cp .env.example .env
```

| Variable | Rôle |
|---|---|
| `DOMAINE` | nom de domaine du serveur, ou `localhost` sur son poste |
| `DB_PASSWORD` | mot de passe de la base (`openssl rand -hex 24`) |
| `JWT_SECRET` | signature des jetons de connexion, 32 caractères au moins (`openssl rand -base64 48`) |
| `ADMIN_MOT_DE_PASSE` | mot de passe du compte créé au premier démarrage, 12 caractères au moins |
| `DB_USER`, `ADMIN_IDENTIFIANT`, `SAUVEGARDE_JOURS` | facultatives (`agripartage`, `admin`, `14`) |

S'il manque une des quatre premières, Docker Compose refuse de démarrer.

### Démarrage avec Docker Compose

```bash
docker compose up -d --build
```

L'application est accessible sur `https://localhost`. Le navigateur affiche un avertissement : en local, le certificat n'est pas public. C'est la configuration de production : l'API et Swagger n'y sont pas accessibles. Mise en ligne, sauvegardes et restauration : [guide de déploiement](docs/deploiement.md).

### Démarrage en développement

`docker-compose.dev.yml` ouvre la base (port 5432) et l'application (port 8080) sur le poste seulement.

Base en conteneur et application lancée par Maven :

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d db
set -a && . ./.env && set +a
mvn spring-boot:run
```

Ou tout en conteneurs, sans Caddy :

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d --build app
```

L'application est alors sur `http://localhost:8080` et **Swagger UI** sur `http://localhost:8080/swagger-ui.html`. Les deux demandent une connexion ; pour essayer l'API dans Swagger UI, obtenir un jeton avec `POST /api/connexion` puis le coller dans « Authorize ».

---

## Tests et intégration continue

Les tests unitaires, `@DataJpaTest` (H2), `@WebMvcTest` et tests d'intégration s'exécutent sans base externe :

```bash
mvn -B verify
```

À chaque push sur `main` et à chaque pull request, GitHub Actions lance ces tests, démarre la configuration de production avec Docker ([`blank.yml`](.github/workflows/blank.yml)) et cherche les failles du code avec CodeQL ([`codeql.yml`](.github/workflows/codeql.yml)). Détails : [Sécurité de la forge GitHub et CI](docs/SECURITE-FORGE.md).

---

## Documentation

- [Guide de déploiement](docs/deploiement.md)
- [Plan de répartition du travail](docs/repartition-travail.md)
- [Dictionnaire des données et règles RG1 à RG52](docs/analyse/dictionnaire_des_donnees.md)
- [Données calculées, synonymes et anomalies](docs/analyse/donnees_calculees_synonymes_anomalies.md)
- [Gestion des cas particuliers par le modèle](docs/analyse/notes%20par%20cas.md)
- [Sécurité de la forge GitHub et CI](docs/SECURITE-FORGE.md)

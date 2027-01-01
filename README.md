# AgriPartage

Application de gestion du matériel agricole partagé d'une **CUMA** (*Coopérative d'Utilisation de Matériel Agricole*), réalisée dans le cadre du **BTS SIO SLAM 2** par **Sami** ([@SLONG3RAS](https://github.com/SLONG3RAS)) et **Yann** ([@uraraharu](https://github.com/uraraharu)).

Le projet couvre la modélisation métier, une **API REST** complète (Lot 1), l'interface web Thymeleaf (Lot 2), la sécurité et le contrôle d'accès par rôle (Lot 3) et la documentation/mise en production (Lot 4).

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

Copier le fichier d'exemple des variables d'environnement et adapter les identifiants PostgreSQL :

```bash
cp .env.example .env
```

Variables utilisées par [application.properties](src/main/resources/application.properties) et [docker-compose.yml](docker-compose.yml) :
- `DB_USER` (par défaut `agripartage`)
- `DB_PASSWORD` (obligatoire)
- `DB_URL` (par défaut `jdbc:postgresql://localhost:5432/agripartage` en local, configuré sur `db:5432` dans Docker Compose)
- `JWT_SECRET` (obligatoire, 32 caractères au moins : `openssl rand -base64 48`) : signature des jetons de connexion
- `ADMIN_IDENTIFIANT` (par défaut `admin`) et `ADMIN_MOT_DE_PASSE` (12 caractères au moins) : compte créé au premier démarrage, si aucun compte n'existe

### Démarrage avec Docker Compose

```bash
docker compose up --build
```

L'application est ensuite accessible sur `http://localhost:8080`, et l'interface interactive **Swagger UI** sur `http://localhost:8080/swagger-ui.html`. Les deux demandent une connexion ; pour essayer l'API dans Swagger UI, obtenir un jeton avec `POST /api/connexion` puis le coller dans « Authorize ».

### Démarrage en développement (base PostgreSQL en conteneur + JVM locale)

```bash
docker compose up -d db
set -a && . ./.env && set +a
mvn spring-boot:run
```

---

## Tests et intégration continue

Les tests unitaires, `@DataJpaTest` (H2), `@WebMvcTest` et tests d'intégration s'exécutent sans base externe :

```bash
mvn -B verify
```

Chaque push et pull request vers `main` exécute cette vérification automatiquement via GitHub Actions ([`.github/workflows/blank.yml`](.github/workflows/blank.yml)).

---

## Documentation

- [Guide d'installation et de déploiement](docs/guide-installation.md)
- [Guide utilisateur par rôle](docs/guide-utilisateur.md)
- [Plan de répartition du travail](docs/repartition-travail.md)
- [Dictionnaire des données et règles RG1 à RG52](docs/analyse/dictionnaire_des_donnees.md)
- [Données calculées, synonymes et anomalies](docs/analyse/donnees_calculees_synonymes_anomalies.md)
- [Gestion des cas particuliers par le modèle](docs/analyse/notes%20par%20cas.md)
- [Sécurité de la forge GitHub et CI](docs/SECURITE-FORGE.md)

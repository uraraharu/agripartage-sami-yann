# Guide d'installation et de déploiement

Ce guide décrit comment configurer, démarrer et vérifier **AgriPartage** en environnement de développement, avec Docker Compose ou en production (PostgreSQL 16 + Java 21).

---

## 1. Prérequis

- **Avec Docker (recommandé pour démarrer rapidement)** : Docker et Docker Compose.
- **Sans Docker pour l'application (JVM locale)** : **Java 21** (JDK), **Maven** (ou `./mvnw`) et une instance **PostgreSQL 16** accessible.
- **Outil utilitaire** : `openssl` pour générer les secrets (`JWT_SECRET`).

---

## 2. Configuration de l'environnement (`.env`)

À la racine du dépôt, copier le modèle de configuration :

```bash
cp .env.example .env
```

Renseigner ensuite les variables obligatoires dans `.env` :

| Variable | Obligatoire | Défaut (`application.properties` / Compose) | Rôle |
| --- | --- | --- | --- |
| `DB_USER` | Non | `agripartage` | Utilisateur PostgreSQL |
| `DB_PASSWORD` | **Oui** | — | Mot de passe PostgreSQL |
| `DB_URL` | Non | `jdbc:postgresql://localhost:5432/agripartage` (local) / `jdbc:postgresql://db:5432/agripartage` (Docker) | URL JDBC de la base |
| `JWT_SECRET` | **Oui** | — | Clé de signature des jetons JWT (**32 caractères minimum**, ex. `openssl rand -base64 48`) |
| `JWT_DUREE` | Non | `8h` | Durée de validité d'un jeton de connexion |
| `ADMIN_IDENTIFIANT` | Non | `admin` | Identifiant du compte administrateur créé au premier démarrage |
| `ADMIN_MOT_DE_PASSE` | **Oui** (1er démarrage) | — | Mot de passe du compte administrateur initial (**12 caractères minimum**) |
| `API_URL` | Non | `http://localhost:8080` | URL de base de l'API REST appelée par les écrans Thymeleaf |
| `FLYWAY_ENABLED` | Non | `true` | Active les migrations Flyway au démarrage |
| `FLYWAY_LOCATIONS` | Non | `classpath:db/migration,classpath:db/demo` | Dossiers de scripts SQL appliqués par Flyway |
| `JPA_DDL_AUTO` | Non | `validate` | Contrôle de cohérence du schéma JPA au démarrage |

> **Important (production)** : ne jamais conserver `DB_PASSWORD=changeme` ni réutiliser un `JWT_SECRET` de test. Le compte initial (`ADMIN_IDENTIFIANT` / `ADMIN_MOT_DE_PASSE`) n'est créé que si la table des comptes est vide au démarrage.

---

## 3. Migrations de base de données (Flyway)

Les scripts SQL sont versionnés et appliqués automatiquement au démarrage lorsque `FLYWAY_ENABLED=true` :

- **`src/main/resources/db/migration/`** (structure obligatoire) :
  - `V1__schema_initial.sql` : schéma complet des tables métier (exploitations, personnes, salariés, catégories, tarifs, matériel, réservations, bons de travail, pièces, interventions, factures).
  - `V3__compte.sql` : table des comptes de connexion (`compte`).
  - `V4__role_compte.sql` : colonne `role` et attribution du rôle aux comptes existants.
- **`src/main/resources/db/demo/`** (jeu de démonstration) :
  - `V2__jeu_demonstration.sql` : données d'exemple (exploitations, matériels, bons, interventions).

Pour un déploiement en production **sans données de démonstration**, positionner :

```bash
FLYWAY_LOCATIONS=classpath:db/migration
```

---

## 4. Démarrage

### Option A — Tout en conteneurs avec Docker Compose

```bash
docker compose up --build
```

Docker Compose lance :
1. `db` (`postgres:16-alpine`) avec le volume persistant `db-data` et un `healthcheck` ;
2. `app` (construit depuis le `Dockerfile`) une fois la base prête, exposé sur le port `8080`.

L'interface web est alors accessible sur `http://localhost:8080` et Swagger UI sur `http://localhost:8080/swagger-ui.html`.

### Option B — Développement local (PostgreSQL en conteneur + JVM locale)

```bash
docker compose up -d db
set -a && . ./.env && set +a
mvn spring-boot:run
```

---

## 5. Création des comptes utilisateurs initiaux

Au premier démarrage, seul le compte administrateur (`ADMIN_IDENTIFIANT`) existe. Les comptes des adhérents, responsables, trésorière et mécaniciens se créent via l'API `/api/comptes` (réservée au rôle `ADMINISTRATEUR`), en les rattachant à une `Personne` (`idPersonne`) ou à un `Salarie` (`matriculeSalarie`).

1. **Obtenir un jeton administrateur** :

```bash
curl -s -X POST http://localhost:8080/api/connexion \
  -H 'Content-Type: application/json' \
  -d '{"identifiant":"admin","motDePasse":"<ADMIN_MOT_DE_PASSE>"}'
```

2. **Créer les comptes métiers** (remplacer `<JETON>` par la valeur du champ `jeton`) :

```bash
# Exemple : compte adhérent rattaché à la personne d'id 1
curl -X POST http://localhost:8080/api/comptes \
  -H 'Authorization: Bearer <JETON>' \
  -H 'Content-Type: application/json' \
  -d '{"identifiant":"j.peyrat","motDePasse":"MotDePasseRobuste1!","idPersonne":1,"role":"ADHERENT"}'

# Exemple : compte mécanicien rattaché au salarié S03
curl -X POST http://localhost:8080/api/comptes \
  -H 'Authorization: Bearer <JETON>' \
  -H 'Content-Type: application/json' \
  -d '{"identifiant":"m.lacour","motDePasse":"MotDePasseRobuste2!","matriculeSalarie":"S03","role":"MECANICIEN"}'
```

Les rôles acceptés sont : `ADHERENT`, `RESPONSABLE_MATERIEL`, `TRESORIERE`, `MECANICIEN` et `ADMINISTRATEUR`.

---

## 6. Vérification et tests automatisés

La suite complète (tests unitaires, `@DataJpaTest` H2, `@WebMvcTest`, migrations Flyway et tests d'intégration API/Web de bout en bout) s'exécute sans base externe :

```bash
mvn -B verify
```

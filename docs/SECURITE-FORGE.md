# Sécurité de la forge (GitHub)

Ce document décrit les règles de protection appliquées au dépôt AgriPartage sur GitHub, et explique pourquoi chacune a été mise en place.

## 1. Ruleset sur la branche `main`

![Configuration du ruleset main](github1.png)

Un ruleset nommé **`main`** a été créé :

- **Statut : Active.** Les règles sont réellement appliquées (et pas seulement évaluées).
- **Liste de contournement (bypass list) vide.** Personne, administrateurs compris, ne peut passer outre les règles.
- **Cible : branche `main`.** C'est la branche de production : elle doit toujours rester stable.

## 2. Règles appliquées à `main`

![Règles du ruleset](github2.png)

| Règle | Effet | Pourquoi |
|---|---|---|
| **Require a pull request before merging** | Aucun commit direct sur `main` : tout passe par une branche puis une pull request (PR). | Chaque changement est tracé et relu. |
| **Required approvals : 1** | Il faut au moins une approbation pour fusionner une PR. | Principe des « quatre yeux ». |
| **Dismiss stale pull request approvals when new commits are pushed** | Une approbation est annulée dès qu'un nouveau commit est poussé. | Empêche de faire valider une version puis de fusionner du code non relu. |
| **Require review from Code Owners** | Les fichiers qui ont un propriétaire (voir le fichier `CODEOWNERS`) doivent être approuvés par ce propriétaire. | Les parties sensibles sont relues par leurs responsables. |
| **Require an additional approval for unattributed Copilot pull requests** | Une PR ouverte par Copilot sans humain associé demande une approbation de plus. | Le code généré par une IA est davantage contrôlé. |
| **Allowed merge methods : Merge, Squash, Rebase** | Les trois méthodes de fusion sont autorisées. | Souplesse pour l'équipe. |
| **Require status checks to pass** | Les vérifications automatiques (CI) doivent réussir avant la fusion. | Pas de code cassé sur `main`. |
| **Block force pushes** | Le `git push --force` est interdit sur `main`. | Empêche de réécrire ou d'effacer l'historique. |

### Fichier CODEOWNERS

Le fichier [`.github/CODEOWNERS`](../.github/CODEOWNERS) désigne les propriétaires du code métier :

```
src/main/java/**/model/ @SLONG3RAS @uraraharu
```

Toute modification des classes du modèle doit donc être approuvée par l'un de ces deux propriétaires.

## 3. Signalement privé des vulnérabilités

![Private vulnerability reporting](github3.png)

L'option **Private vulnerability reporting** est activée : un utilisateur peut signaler une faille aux mainteneurs de manière confidentielle, sans la rendre publique dans une issue avant qu'elle soit corrigée.

## 4. Dependabot

![Configuration Dependabot](github4.png)

- **Dependabot alerts : On.** Le dépôt reçoit une alerte quand une dépendance a une vulnérabilité connue.
- **Dependabot auto-triage rules : 1 règle active.** Les alertes sont triées automatiquement.
- **Dependabot security updates : On.** Une PR de correctif est ouverte automatiquement quand un patch existe.
- **Dependabot version updates :** configurées dans [`.github/dependabot.yml`](../.github/dependabot.yml). Les dépendances **Maven** et les **GitHub Actions** sont vérifiées chaque semaine :

```yaml
version: 2
updates:
  - package-ecosystem: "maven"
    directory: "/"
    schedule:
      interval: "weekly"
  - package-ecosystem: "github-actions"
    directory: "/"
    schedule:
      interval: "weekly"
```

Les PR ouvertes par Dependabot sont soumises aux règles de `main` : approbation et checks obligatoires.

## 5. Protection des secrets

![Secret Protection](github5.png)

- **Secret Protection activé :** GitHub analyse le dépôt en continu pour y détecter des secrets (clés d'API, jetons, mots de passe).
- **Push protection : On.** Un push qui contient un secret reconnu est **bloqué** avant même d'arriver sur le dépôt.

## 6. Intégration continue (CI)

### À quoi sert une CI

**CI = intégration continue** (*Continuous Integration*). À chaque modification proposée, un serveur compile le projet et lance tous les tests automatiquement, sans que personne ait à le faire à la main. Le résultat est affiché sur la pull request : une coche verte ✅ ou une croix rouge ❌.

### Où elle est configurée

La CI est un workflow **GitHub Actions** défini dans [`.github/workflows/blank.yml`](../.github/workflows/blank.yml) ; l'analyse de sécurité est dans [`codeql.yml`](../.github/workflows/codeql.yml). Le fichier est versionné avec le code. GitHub le lit et exécute les jobs sur ses propres machines (*runners*, ici `ubuntu-latest`). Les résultats apparaissent dans l'onglet **Actions** du dépôt et sur chaque pull request.

```yaml
name: CI

# Compile, teste et démarre l'application complète à chaque push et pull request vers main.
# L'analyse de sécurité du code est dans codeql.yml.
on:
  push:
    branches: [ "main" ]
  pull_request:
    branches: [ "main" ]
  workflow_dispatch:

permissions:
  contents: read

# Un nouveau push sur une pull request annule l'exécution précédente, devenue inutile.
concurrency:
  group: ci-${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: ${{ github.event_name == 'pull_request' }}

jobs:
  # Garder le nom « build » : c'est le nom du check affiché sur les pull requests.
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 15

    steps:
      - name: Récupérer le code
        uses: actions/checkout@v4

      # Java 21 imposé par le pom.xml ; le cache Maven évite de retélécharger
      # toutes les dépendances à chaque exécution (erreurs 429 de Maven Central).
      - name: Installer Java 21
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "21"
          cache: maven

      - name: Compiler et tester
        run: mvn -B -ntp verify

  # Construit l'image et démarre la configuration de production (P2) avec des secrets jetables.
  image:
    runs-on: ubuntu-latest
    timeout-minutes: 15

    steps:
      - name: Récupérer le code
        uses: actions/checkout@v4

      - name: Construire l'image, démarrer et vérifier
        run: bash .github/scripts/verifier-pile.sh
```

### Ce que fait chaque partie

| Élément | Rôle |
|---|---|
| `on: pull_request` (vers `main`) | La CI tourne sur chaque pull request, **avant** la fusion : c'est là qu'elle protège `main`. |
| `on: push` (sur `main`) | Elle tourne aussi après chaque fusion, pour vérifier que `main` reste vert une fois les changements combinés. |
| `workflow_dispatch` | Permet de relancer la CI à la main depuis l'onglet Actions. |
| `permissions: contents: read` | Le jeton fourni au workflow peut seulement **lire** le dépôt : un workflow compromis ou une action tierce malveillante ne peut ni pousser du code, ni modifier les issues ou les releases (principe du moindre privilège). |
| `runs-on: ubuntu-latest` | Machine neuve et identique à chaque exécution : pas de « ça marche sur mon poste ». |
| `actions/checkout@v4` | Récupère le code de la branche à vérifier. |
| `actions/setup-java@v4` (Temurin 21) | Installe le JDK 21 exigé par le `pom.xml` (`<java.version>21</java.version>`). |
| `cache: maven` | Garde les dépendances Maven entre deux exécutions : build plus rapide (environ 30 s) et moins de requêtes vers Maven Central, qui répondait par des erreurs 429 (trop de requêtes) avant l'ajout du cache. |
| `mvn -B -ntp verify` | Compile, lance tous les tests et construit le jar. `-B` : mode non interactif ; `-ntp` : n'affiche pas la progression des téléchargements (journal lisible). |

### Les vérifications affichées sur une pull request

| Check | Ce qu'il fait |
|---|---|
| `build` | Compile et lance tous les tests. |
| `image` | Construit l'image Docker et démarre la configuration de production (voir [`verifier-pile.sh`](../.github/scripts/verifier-pile.sh)) : quatre conteneurs en bonne santé, HTTPS, API et Swagger fermés à l'extérieur, sauvegarde puis restauration. |
| `codeql (java-kotlin)` | Cherche les failles dans le code Java : injection, données non contrôlées, mauvais chiffrement… |
| `codeql (actions)` | Cherche les failles dans les workflows eux-mêmes. |

CodeQL tourne aussi chaque lundi, car de nouvelles failles sont reconnues même quand le code ne change pas. Ses résultats sont dans l'onglet **Security → Code scanning**.

### Ce que vérifie `mvn verify` dans ce projet

1. **Compilation** du code et des tests (Java 21).
2. **Tous les tests JUnit 5** (plus de 500 au 16/12/2026), dont :
   - les tests unitaires des entités (règles de gestion RGxx, invariants) ;
   - les tests des services avec Mockito ;
   - les tests des controllers REST (`@WebMvcTest`) ;
   - les tests de persistance (`@DataJpaTest`), sur une base **H2 en mémoire** (configuration [`src/test/resources/application.properties`](../src/test/resources/application.properties)). La CI n'a donc besoin d'aucune base PostgreSQL ni d'aucun mot de passe.
3. **Packaging** du jar Spring Boot.

Si une étape échoue, le job `build` est marqué en échec et la pull request affiche une croix rouge.

### Sécurité de la CI elle-même

- **Aucun secret du dépôt** n'est utilisé : les tests tournent sur H2, et le job `image` génère des secrets jetables à chaque exécution. Les vraies informations de connexion PostgreSQL sont lues dans des variables d'environnement (`DB_URL`, `DB_USER`, `DB_PASSWORD`, voir [`src/main/resources/application.properties`](../src/main/resources/application.properties)) et ne sont jamais dans le dépôt ; [`.env.example`](../.env.example) ne donne que le modèle de `DB_USER` et `DB_PASSWORD`.
- **Jeton en lecture seule** (`permissions: contents: read`), voir le tableau ci-dessus. Seule exception : `security-events: write` pour CodeQL, qui doit publier ses résultats.
- **Aucune action tierce** : seulement celles de GitHub. L'image Docker est construite par une simple commande.
- **Pull requests venant d'un fork** : GitHub ne transmet pas les secrets du dépôt aux workflows déclenchés par `pull_request` depuis un fork, et le jeton reste en lecture seule. Un contributeur extérieur ne peut donc pas utiliser la CI pour voler un secret.
- **Actions tenues à jour** : Dependabot (section 4) surveille l'écosystème `github-actions` et propose chaque semaine une PR quand `actions/checkout` ou `actions/setup-java` ont une nouvelle version.
- Les actions sont référencées par une **version majeure** (`@v4`), pas par un commit précis (SHA). C'est plus simple à maintenir, mais une action compromise sur cette version serait exécutée. L'épinglage par SHA serait plus sûr ; il n'est pas fait ici car les actions sont officielles (GitHub) et le jeton est en lecture seule.

### Ce contre quoi elle protège

- **Le code qui ne compile pas** : erreur de syntaxe, import manquant, dépendance absente.
- **Les régressions** : une modification qui casse une règle de gestion déjà testée fait échouer les tests.
- **Le « ça marche sur ma machine »** : environnement propre et identique à chaque fois (même JDK, même OS).
- **Les oublis** : on peut oublier de lancer `mvn test` avant de pousser ; la CI le fait toujours.
- **Les problèmes d'intégration** : deux développeurs modifient le code en parallèle ; la CI vérifie le résultat combiné.

### Ce contre quoi elle ne protège pas

- **Des tests insuffisants** : la CI ne vérifie que ce que les tests vérifient. Une règle non testée peut être fausse avec une CI verte.
- **Toutes les failles** : CodeQL reconnaît des erreurs connues, pas une règle métier oubliée (par exemple un adhérent qui voit une autre exploitation). Les dépendances vulnérables sont signalées par Dependabot (section 4).
- **Une fusion malgré une CI rouge** : voir le point suivant.

### Lien avec le ruleset : état réel au 01/01/2027

La règle **Require status checks to pass** exige le check **`build`** : une pull request dont les tests échouent ne peut pas être fusionnée. Le 16/12/2026, cette liste était encore vide.

**À faire** (par un administrateur du dépôt), après la première exécution des nouveaux checks : *Settings → Rules → Rulesets → main → Require status checks to pass → Add checks* : ajouter **`image`**, **`codeql (java-kotlin)`** et **`codeql (actions)`**. Sans cela, ils s'affichent mais ne bloquent pas la fusion.

Ces checks CodeQL vérifient que l'analyse s'est terminée. Pour bloquer aussi une fusion qui ajoute une faille, activer dans le même ruleset **Require code scanning results** (outil CodeQL).

### Capture : push direct refusé sur `main`

Le ruleset (sections 1 et 2) refuse tout push direct sur `main` : tout passe par une pull request, donc par la CI.

![Push direct refusé sur main](ss-20261202-173129.png)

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


## Capture d'un push direct refusé sur main

![Test refusé sur main](ss-20261202-173129.png)

## 6. CI 

# À quoi sert une CI
 
**CI = Intégration Continue** (*Continuous Integration*). C'est un processus automatique qui, à chaque modification du code, compile le projet et lance les tests, sans que personne ait à le faire à la main.
 
## Où elle est configurée
 
Dans ce projet, la CI est définie par un fichier YAML :
 
```
.github/workflows/blank.yml
```

Ce fichier est versionné avec le code dans le dépôt Git. GitHub le lit automatiquement et exécute les jobs sur ses serveurs (les *runners*, ici `ubuntu-latest`). Les résultats apparaissent :
 
- dans l'onglet **Actions** du dépôt ;
- directement dans la page de la **pull request**, avec une coche verte ✅ ou une croix rouge ❌.
### Exemple de configuration (uniquement sur les pull requests)
 
```yaml
# This is a basic workflow to help you get started with Actions

name: CI

# Controls when the workflow will run
on:
  # Triggers the workflow on push or pull request events but only for the "main" branch
  push:
    branches: [ "main" ]
  pull_request:
    branches: [ "main" ]

  # Allows you to run this workflow manually from the Actions tab
  workflow_dispatch:

permissions: 
  contents: read

# A workflow run is made up of one or more jobs that can run sequentially or in parallel
jobs:
  # This workflow contains a single job called "build"
  build:
    # The type of runner that the job will run on
    runs-on: ubuntu-latest

    # Steps represent a sequence of tasks that will be executed as part of the job
    steps:
      # Checks-out your repository under $GITHUB_WORKSPACE, so your job can access it
      - uses: actions/checkout@v4

      # Runs a single command using the runners shell
      - name: Run a one-line script
        run: echo Hello, world!

      # Runs a set of commands using the runners shell
      - name: Build and verify with Maven
        run: mvn -B verify
        
          echo Add other actions to build,
          echo test, and deploy your project.
```
 
## Ce contre quoi elle protège
 
- **Le code qui ne compile pas** : une erreur de syntaxe ou une dépendance manquante est détectée avant le merge.
- **Les régressions** : si une modification casse une fonctionnalité existante, les tests échouent et le signalent.
- **Le « ça marche sur ma machine »** : le build tourne dans un environnement propre et identique à chaque fois (même JDK, même OS), pas sur le poste d'un développeur avec sa configuration particulière.
- **Les oublis humains** : on peut oublier de lancer les tests avant de pousser. La CI le fait systématiquement.
- **Une branche `main` cassée** : c'est le bénéfice principal. Une `main` qui reste toujours saine, c'est une base fiable pour toute l'équipe et pour les déploiements.
- **Les problèmes d'intégration** : plusieurs personnes modifient le code en parallèle, la CI vérifie que les changements fonctionnent bien ensemble.
## Ce qu'elle ne protège pas
 
- Si les **tests sont insuffisants**, la CI passera au vert même avec des bugs : elle ne vérifie que ce que les tests vérifient.
- Elle **ne bloque rien par défaut** : une PR avec une CI rouge peut quand même être mergée.
 
## Dans ce projet concrètement
 
La commande `mvn -B verify` fait :
 
1. compilation du code ;
2. exécution des tests unitaires ;
3. packaging et tests d'intégration éventuels.
Si l'une de ces étapes échoue, le job est marqué en échec et la PR est signalée comme non valide.
 


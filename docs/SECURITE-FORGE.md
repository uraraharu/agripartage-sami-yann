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

![Test refusé sur main](github6.png)

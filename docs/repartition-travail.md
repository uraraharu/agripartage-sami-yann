# Plan de répartition du travail – AgriPartage

Équipe : **Sami** (@SLONG3RAS) et **Yann** (@uraraharu).
État au 2026-12-16 (plan initial du 2026-12-09). Le lot 1 est presque terminé : il reste **E1** (en cours), **E3** et **E5**. Le lot 2 (interface web) peut démarrer : voir le réseau PERT en section 5.

Le sujet ne demande que la couche modèle ; l'équipe va jusqu'à une **application web complète**, en 4 lots :

| Lot | Sami | Yann |
|---|---|---|
| 1 — Modèle et API REST | Personne, TauxHoraire, Piece, Reservation, Intervention | CI, Tarif, Materiel, BonTravail, Facture |
| 2 — Interface web | Exploitations, salariés, réservations, atelier, tableau de bord | Socle web, catégories et tarifs, matériel, bons, facturation |
| 3 — Comptes et sécurité | Rôles, règles d'accès | Connexion, durcissement |
| 4 — Mise en production | Migrations, documentation | Docker, CI complète |

## 1. Point de départ (déjà fait, hors plan)

- Analyse : dictionnaire des données, règles RG1 à RG52, données calculées / synonymes / anomalies, notes par cas, MCD.
- Sécurité de la forge : ruleset `main`, CODEOWNERS, Dependabot, protection des secrets (`docs/SECURITE-FORGE.md`, sections 1 à 5).
- Socle technique : Spring Boot, JPA, PostgreSQL / H2, Docker, starters web et Thymeleaf, package `commun` (gestion des erreurs).
- Features complètes (entité, DTO, Repository, Service, Controller, tests) : `exploitation` (+ `FormeJuridique`), `categorie` (+ `UniteFacturation`), `salarie` (+ `Poste`).

### 1 bis. Avancement du lot 1 au 2026-12-16

| État | Sami | Yann |
|---|---|---|
| Fusionné dans `main` | A3 Personne, A4 Liens Personne, A6 TauxHoraire, B5 Piece, C1 Reservation, D1 Intervention, D2 UtilisationPiece, E2 Test complet | A1 CI, A2 CODEOWNERS, A5 Tarif, B1 Materiel, B2 Automoteur, B3 OutilAttele, B4 Liens matériel, C2 BonTravail, D3 Facture, E4 Doc de la CI |
| En cours | – | **E1 Facture du mois** (branche `E1-Facture-du-mois`, pas encore de PR) |
| À faire | **E3** Règles déduites, **E5** README (le `README.md` contient encore « a faire : Présentation du projet ») | – |
| À faire à deux | E6 Revue finale, après E1, E3, E5 | E6 Revue finale |

À ranger sur GitHub : les issues #45 (B2), #50 (C2) et #57 (E4) sont encore ouvertes alors que leur travail est fusionné ; l'issue #59 (E6) est fermée alors que la revue finale ne peut pas encore avoir eu lieu.

## 2. Principes de répartition

- **Une feature = un responsable = une branche = une PR.** La feature est livrée complète : entité, DTO, Repository, Service, Controller, tests, entrée dans le journal (checklist de l'agent `agripartage-modele`).
- **Relecture croisée** : chaque PR est approuvée par l'autre membre (ruleset `main` : 1 approbation + code owners).
- **Deux flux parallèles** qui suivent les dépendances du modèle :
  - **Sami** : flux « personnes et usages » (Personne, TauxHoraire, Pièce, Réservation, Intervention) ;
  - **Yann** : flux « matériel et argent » (CI, Tarif, Matériel, Bon de travail, Facture).
- Quand une feature dépend d'une feature de l'autre flux encore en cours, on commence par la partie autonome et on branche l'association après la fusion de la dépendance.

## 3. Relais entre Sami et Yann

Six tâches du lot 1 attendent une tâche de l'autre personne ; E6 (revue finale) se fait à deux, après tout le reste.

| Tâche | Attend | Pourquoi |
|---|---|---|
| C1 Reservation (Sami) | B1 Materiel, B4 Liens du matériel (Yann) | Une réservation porte sur un matériel ; seul son responsable la confirme. |
| D1 Intervention (Sami) | C2 BonTravail, B1 (Yann) | Une intervention porte sur un matériel ; une casse est rattachée à un bon. |
| E2 Test de bout en bout (Sami) | D3 Facture (Yann) | Le test se termine par la facture 2026-0214. |
| B4 Liens du matériel (Yann) | A3 Personne (Sami) | Le responsable d'un matériel est une Personne. |
| C2 BonTravail (Yann) | A6 TauxHoraire, C1 Reservation (Sami) | `montantHT()` utilise le taux du chauffeur ; un bon peut venir d'une réservation. |
| D3 Facture (Yann) | D1 Intervention (Sami) | Les franchises de casse viennent des interventions. |

**Limiter l'attente** : C2 sans le lien réservation, D1 sans le cas casse, D3 sans les franchises, B4 sans le responsable, puis on ajoute le lien après la fusion de l'autre tâche. Trois points bloquent vraiment : **A3 Personne** (Sami, en premier), **B1 Materiel** (Yann, tôt), **A6 TauxHoraire** (Sami, avant `montantHT()`).

## 3 bis. Graphe PERT du lot 1

![Graphe PERT du lot 1](pert-lot1.png)

Pas encore de dates : le PERT donne l'**ordre** des tâches, compté en étapes et non en jours. Une case = une tâche (numéro, étape à partir de laquelle elle peut commencer) ; bande du haut : Sami, bande du bas : Yann ; en rouge, la plus longue chaîne de dépendances (8 étapes), qui passe cinq fois de l'un à l'autre.

| Étape | Sami | Yann |
|---|---|---|
| 1 | **A3 Personne**, A6 TauxHoraire, B5 Piece, E3 Règles déduites, E5 README | A1 CI, A2 CODEOWNERS, **A5 Tarif**, **B1 Materiel** |
| 2 | A4 Liens Personne | B2 Automoteur, B3 OutilAttele, **B4 Liens matériel**, E4 Doc de la CI |
| 3 | **C1 Reservation** | *attend l'autre* |
| 4 | *attend l'autre* | **C2 BonTravail** |
| 5 | **D1 Intervention** | *attend l'autre* |
| 6 | **D2 UtilisationPiece** | **D3 Facture** |
| 7 | **E2 Test complet** | **E1 Facture du mois** |
| 8 | **E6 Revue finale** (à deux) | **E6 Revue finale** (à deux) |

En gras : la plus longue chaîne. « Attend l'autre » : c'est le moment d'avancer les tâches indépendantes (E3, E5, A2, A4, B3, B5, E4…).

## 4. Lot 1 – Modèle et API REST (presque terminé, voir 1 bis)

### Phase A – Fondations (en parallèle, tout de suite)

| # | Tâche | Responsable | Dépend de | Règles | Issue |
|---|---|---|---|---|---|
| A1 | Réparer la CI : `setup-java` 21 + `mvn -B verify` (le workflow `blank.yml` ne configure pas Java 21 alors que le `pom.xml` l'exige, et garde des lignes du modèle d'exemple ; or les checks sont obligatoires sur `main`) | Yann | – | – | #38 |
| A2 | Mettre à jour `CODEOWNERS` : le motif `src/main/java/**/model/` ne correspond plus à rien depuis le passage à l'organisation par feature | Yann | – | – | #39 |
| A3 | Feature `personne` : nom, prénom, téléphone, e-mail | Sami | Exploitation ✔ | RG4 | #40 |
| A4 | Liens Exploitation ↔ Personne : `ajouterMembre` / `retirerMembre`, représentant unique choisi parmi les membres | Sami | A3 | RG4, RG5, RG6 | #41 |
| A5 | Classe d'association `Tarif` (catégorie × année, prix > 0) + `Categorie.tarifPour(annee)` | Yann | Categorie ✔ | RG16 à RG19 | #42 |
| A6 | Classe d'association `TauxHoraire` (salarié × année, taux > 0) + `Salarie.tauxPour(annee)` | Sami | Salarie ✔ | RG36 | #43 |

### Phase B – Matériel et pièces

| # | Tâche | Responsable | Dépend de | Règles | Issue |
|---|---|---|---|---|---|
| B1 | `Materiel` abstraite (`JOINED`), `EtatMateriel`, numéro d'inventaire XXX-NN, lien catégorie | Yann | Categorie ✔ | RG7, RG8, RG9, RG12, RG13 | #44 |
| B2 | `Automoteur` : puissance, compteur qui ne fait qu'augmenter, immatriculation unique si renseignée | Yann | B1 | RG10, RG15 | #45 |
| B3 | `OutilAttele` : largeur de travail, puissance minimale | Yann | B1 | RG11 | #46 |
| B4 | Liens Matériel → responsable (Personne) et Catégorie → Tarif | Yann | A3, A5, B1 | RG14 | #47 |
| B5 | Feature `piece` : référence, libellé, prix, stock ≥ 0 | Sami | – | RG44 | #48 |

### Phase C – Usages du matériel

| # | Tâche | Responsable | Dépend de | Règles | Issue |
|---|---|---|---|---|---|
| C1 | Feature `reservation` : `EtatReservation`, constructeur (fin > début), `chevauche`, `confirmer` (par le responsable, matériel disponible, sans chevauchement confirmé), `annuler`, lien bidirectionnel Matériel ↔ Réservation | Sami | A3, B1, B4 | RG20 à RG26 | #49 |
| C2 | Feature `bondetravail` : quantité > 0, compteurs d'automoteur, chauffeur (chauffeur-mécanicien, heures ≤ heures moteur), réservation facultative cohérente, `montantHT()` avec le tarif et le taux **de l'année du bon** | Yann | A5, A6, B2, C1 | RG27 à RG35, RG37 | #50 |

### Phase D – Atelier et facturation

| # | Tâche | Responsable | Dépend de | Règles | Issue |
|---|---|---|---|---|---|
| D1 | Feature `intervention` : `TypeIntervention`, un matériel et un salarié, casse ⇒ bon + franchise obligatoires | Sami | B1, C2 | RG38 à RG41 | #51 |
| D2 | Classe d'association `UtilisationPiece` : quantité > 0, prix figé, baisse du stock ; `coutPieces()` et `Materiel.coutEntretien(annee)` | Sami | B5, D1 | RG42 à RG44 | #52 |
| D3 | Feature `facture` : numéro AAAA-NNNN, `StatutFacture`, `ajouterBon` (non facturé, même exploitation, même mois), franchises, `totalHT()` / `totalTTC()`, échéance à 30 jours, retard, paiement | Yann | C2, D1 | RG45 à RG52 | #53 |

### Phase E – Intégration et finitions (à deux)

| # | Tâche | Responsable | Dépend de |
|---|---|---|---|
| E1 | Service de génération de la facture mensuelle d'une exploitation (bons du mois + franchises, numérotation remise à 0001 chaque année) | Yann | D3 |
| E2 | Test de bout en bout sur l'exemple des documents : bon 0412 → fiche A-2026-087 → facture 2026-0214 (HT 3 104,50 €, TTC 3 725,40 €), recalcul 2027 au tarif 2026 | Sami | D2, D3 |
| E3 | Trancher les règles déduites (D) — RG13, RG26, RG32, RG35, RG37, RG44 : choisir l'hypothèse retenue, la justifier dans `docs/analyse`, vérifier que le code la suit | Sami | – |
| E4 | Compléter `docs/SECURITE-FORGE.md` section 6 (CI) une fois A1 en place | Yann | A1 |
| E5 | Rédiger la présentation du projet dans le `README.md` | Sami | – |
| E6 | Revue finale du lot : checklist de l'agent, couverture de tests ≥ 80 %, journal à jour | les deux | tout le lot |

### Bilan de charge du lot 1

| | Sami | Yann |
|---|---|---|
| Features | Personne, TauxHoraire, Pièce, Réservation, Intervention, UtilisationPiece | Tarif, Matériel, Automoteur, OutilAttele, Bon de travail, Facture |
| Transverse | test de bout en bout, validation des règles (D), README | CI, CODEOWNERS, génération mensuelle, doc CI |

La Facture et le Bon de travail sont les plus lourds : ils sont chez Yann, compensés côté Sami par la Réservation, l'Intervention et ses pièces, et le test de bout en bout.

## 5. Lots 2 à 4 – Application web complète

Les lots se chevauchent : chaque tâche démarre dès que ses prérequis (colonne « Dépend de ») sont fusionnés.

### Lot 2 – Interface web (Thymeleaf, branchée sur l'API)

Chaque écran est un client de l'API REST du lot 1. W1 bloque tous les écrans. Les prérequis du lot 1 sont tous fusionnés, sauf E1, dont dépend W9.

| # | Tâche | Responsable | Dépend de | Règles |
|---|---|---|---|---|
| W1 | Socle web : URL de l'API configurable, client HTTP commun, erreurs `ErreurReponse` (400/404/409) affichées en clair, mise en page commune | Yann | A1 | – |
| W2 | Écrans Exploitations et personnes : listes, fiches, membres, représentant | Sami | W1, A4 | RG1 à RG6 |
| W3 | Écrans Salariés : fiches, poste, taux horaire par année | Sami | W1, A6 | RG36 |
| W4 | Écrans Réservations : planning par matériel, demande, confirmation par le responsable, annulation, conflits | Sami | W1, C1 | RG20 à RG26 |
| W5 | Écrans Atelier : interventions, pièces utilisées, stock | Sami | W1, D2 | RG38 à RG44 |
| W6 | Écrans Catégories et tarifs annuels | Yann | W1, A5 | RG16 à RG19 |
| W7 | Écrans Matériel : parc, état, responsable, coût d'entretien annuel | Yann | W1, B4 | RG7 à RG15 |
| W8 | Écrans Bons de travail : saisie après utilisation, compteurs, chauffeur, montant HT | Yann | W1, C2 | RG27 à RG35 |
| W9 | Écrans Facturation : génération du mois, détail des factures, paiement, retards | Yann | W1, E1 | RG45 à RG52 |
| W10 | Tableau de bord : réservations du jour, matériels en panne, factures en retard | Sami | W4, W9 | – |

#### Réseau PERT du lot 2

![Réseau PERT du lot 2](pert-lot2.png)

Comme pour le lot 1, on compte en **étapes** (une tâche = une étape), sans dates. Chaque case donne l'étape au plus tôt, l'étape au plus tard et la marge. Seules les dépendances techniques sont tracées, et E1 (lot 1, en cours) y figure parce que W9 l'attend.

| Tâche | Antériorités | Au plus tôt | Au plus tard | Marge |
|---|---|---|---|---|
| E1 Facture du mois (lot 1) | – | 1 | 1 | 0 |
| **W1** Socle web | – (A1 ✔) | 1 | 1 | 0 |
| W2 Exploitations et personnes | W1 | 2 | 3 | 1 |
| W3 Salariés | W1 | 2 | 3 | 1 |
| **W4** Réservations | W1 | 2 | 2 | 0 |
| W5 Atelier | W1 | 2 | 3 | 1 |
| W6 Catégories et tarifs | W1 | 2 | 3 | 1 |
| W7 Matériel | W1 | 2 | 3 | 1 |
| W8 Bons de travail | W1 | 2 | 3 | 1 |
| **W9** Facturation | W1, E1 | 2 | 2 | 0 |
| **W10** Tableau de bord | W4, W9 | 3 | 3 | 0 |

**Chemins critiques** (3 étapes) : W1 → W4 → W10, W1 → W9 → W10 et E1 → W9 → W10. Un retard sur W1, W4, W9 ou E1 retarde le tableau de bord, donc la fin du lot.

**Ordre conseillé** (chacun ne fait qu'une tâche à la fois) : W1 bloque tous les écrans de Sami, qui avance d'abord les deux tâches restantes du lot 1. Les tâches critiques passent en premier.

| Étape | Sami | Yann |
|---|---|---|
| 1 | E3 Règles déduites (lot 1) | **E1 Facture du mois** (déjà commencée) |
| 2 | E5 README (lot 1) | **W1 Socle web** |
| 3 | **W4 Réservations** | **W9 Facturation** |
| 4 | **W10 Tableau de bord** | W6 Catégories et tarifs |
| 5 | W2 Exploitations et personnes | W7 Matériel |
| 6 | W3 Salariés | W8 Bons de travail |
| 7 | W5 Atelier | S1 Connexion (lot 3) |

Le lot 2 se termine à l'étape 7, avec W5 côté Sami. Yann finit ses écrans à l'étape 6 et démarre donc le lot 3 à l'étape 7 (S1 ne dépend que de W1), et S2 (Sami) suit S1. E6 (revue finale du lot 1, à deux) se cale dès que E1, E3 et E5 sont fusionnés, par exemple entre les étapes 2 et 3.

### Lot 3 – Comptes et sécurité

Rôles tirés du sujet : adhérent, responsable de matériel, trésorière, mécanicien, plus un administrateur.

| # | Tâche | Responsable | Dépend de | Règles |
|---|---|---|---|---|
| S1 | Connexion : Spring Security, mots de passe hachés, compte lié à une Personne ou un Salarié, identité transmise de la couche web à l'API | Yann | W1 | – |
| S2 | Rôles : accès aux écrans et à l'API selon le rôle | Sami | S1 | – |
| S3 | Règles d'accès métier : un adhérent ne voit que son exploitation, seul le responsable confirme, factures au représentant | Sami | S2, C1, D3 | RG6, RG24 |
| S4 | Durcissement : CSRF, en-têtes de sécurité, sessions, erreurs sans détail technique, limite d'essais de connexion, changement de mot de passe, tests de sécurité | Yann | S1 | – |

**Décisions pour S4** (2027-01-01) :

- **Essais de connexion** : 5 échecs, puis 15 minutes de blocage, comptés en mémoire par identifiant et adresse IP (pas par identifiant seul, qui permettrait de bloquer quelqu'un d'autre). Le compteur repart à zéro au redémarrage.
- **Session** : fermée après 30 minutes d'inactivité ; le jeton de l'API dure 8 h au maximum.
- **Jeton après déconnexion** : il reste valable jusqu'à son expiration. Limite acceptée et documentée, sans liste de révocation : par les écrans, il ne quitte jamais le serveur.
- **Changement de mot de passe** : ajouté à S4, aucune autre tâche ne le prévoyait.
- **HTTPS** (voir P2) : cookie de session `Secure`, `HttpOnly` et `SameSite` ; en-tête HSTS activé seulement avec un vrai domaine, pas sur `localhost`. Derrière Caddy, l'adresse IP du visiteur est lue dans les en-têtes transmis par lui seul, sinon la limite d'essais compterait tout le monde ensemble.
- **À traiter aussi** : page d'erreur 403, et confirmations de suppression `onsubmit` (`interventions/detail.html`, `pieces/liste.html`) à déplacer dans un fichier JavaScript, car la politique de contenu (CSP) les bloquerait.

### Lot 4 – Mise en production

| # | Tâche | Responsable | Dépend de |
|---|---|---|---|
| P1 | Migrations de schéma : Flyway à la place de `ddl-auto=update`, jeu de démonstration tiré des documents A à E | Sami | lot 1 |
| P2 | Docker de production : image, docker-compose, secrets dans `.env`, vérification de santé | Yann | P1 |
| P3 | CI complète : build, tests, image Docker, analyse de sécurité du code | Yann | A1, P2 |
| P4 | Documentation : guide d'installation, guide utilisateur par rôle | Sami | W10, S3 |
| P5 | Recette finale : scénarios complets dans l'interface (réserver, utiliser, facturer), tests de bout en bout | les deux | tout |

**Décision pour P2** (2027-01-01) : l'application doit être **prête à déployer comme une vraie application, donc sécurisée**. Elle est testée en local avec la même configuration Docker que sur un serveur : seules les valeurs du `.env` changent (domaine, secrets).

Mise en œuvre proposée :

- **HTTPS** : un conteneur Caddy devant l'application. Certificat public automatique avec un vrai domaine, certificat local pour `localhost`.
- **Réseau** : seul Caddy publie des ports (80 et 443). L'application et PostgreSQL ne sont joignables que par les autres conteneurs ; `/api` et Swagger restent fermés à l'extérieur (confirmé le 2027-01-01).
- **Secrets** : dans `.env`, jamais dans l'image ni dans git ; démarrage refusé s'il en manque un.
- **Données** : sauvegarde automatique de la base et restauration testée. Le jeu de démonstration reste tel que livré par P1.
- **Exploitation** : vérification de santé, redémarrage automatique, limite de mémoire, versions d'images fixées.

### Réseau PERT des lots 3 et 4

![Réseau PERT des lots 3 et 4](pert-lots3-4.png)

Un seul réseau pour les deux lots, car P4 (lot 4) dépend de S3 (lot 3). Même lecture que pour le lot 2 : une tâche = une étape, sans dates, et l'étape 1 est la première du lot 3. W10 (lot 2) y figure en gris parce que P4 l'attend ; son étape au plus tôt suppose W9 déjà fusionnée.

| Tâche | Antériorités | Au plus tôt | Au plus tard | Marge |
|---|---|---|---|---|
| **S1** Connexion | – (W1 ✔) | 1 | 1 | 0 |
| **S2** Rôles | S1 | 2 | 2 | 0 |
| **S3** Règles d'accès métier | S2 (C1 ✔, D3 ✔) | 3 | 3 | 0 |
| S4 Durcissement | S1 | 2 | 4 | 2 |
| P1 Migrations de schéma | – (code du lot 1 ✔) | 1 | 2 | 1 |
| P2 Docker de production | P1 | 2 | 3 | 1 |
| P3 CI complète | P2 (A1 ✔) | 3 | 4 | 1 |
| W10 Tableau de bord (lot 2) | W9 | 1 | 3 | 2 |
| **P4** Documentation | W10, S3 | 4 | 4 | 0 |
| **P5** Recette finale (à deux) | P4, S4, P3 et la fin du lot 2 | 5 | 5 | 0 |

**Chemin critique** (5 étapes) : S1 → S2 → S3 → P4 → P5. Un retard sur S1 (Yann) bloque les trois tâches critiques de Sami, donc la fin du projet.

**Ordre conseillé** (chacun ne fait qu'une tâche à la fois, lot 2 terminé sauf W10) :

| Étape | Sami | Yann |
|---|---|---|
| 1 | P1 Migrations de schéma | **S1 Connexion** |
| 2 | **S2 Rôles** | P2 Docker de production |
| 3 | **S3 Règles d'accès métier** | P3 CI complète |
| 4 | W10 Tableau de bord (lot 2) | S4 Durcissement |
| 5 | **P4 Documentation** | *relecture, préparation de P5* |
| 6 | **P5 Recette finale** (à deux) | **P5 Recette finale** (à deux) |

Il faut 6 étapes au lieu de 5 : Sami a cinq tâches à faire seul avant la recette (P1, S2, S3, W10, P4). P1 passe en premier parce que P2 et P3 l'attendent. S4 vient après S2 et S3 pour ne pas modifier la configuration de sécurité à deux en même temps, et pour tester les règles d'accès définitives.

### Charge de travail (en tâches, une tâche à deux compte pour moitié)

| | Sami | Yann |
|---|---|---|
| Lot 1 | 10,5 | 11,5 |
| Lot 2 | 5 | 5 |
| Lot 3 | 2 | 2 |
| Lot 4 | 2,5 | 2,5 |
| **Total** | **20 sur 41 (49 %)** | **21 sur 41 (51 %)** |

## 6. Issues GitHub

Une issue par tâche, assignée à son responsable (les tâches « à deux » aux deux) et rangée en Todo dans le Kanban. Les anciennes issues (#10 à #30) sont fermées et retirées du tableau.

| Tâches | Issues |
|---|---|
| A1 à A6 | #38 à #43 |
| B1 à B5 | #44 à #48 |
| C1, C2 | #49, #50 |
| D1 à D3 | #51 à #53 |
| E1 à E6 | #54 à #59 |
| W1 à W10 | #60 à #69 |
| S1 à S4 | #70 à #73 |
| P1 à P5 | #74 à #78 |

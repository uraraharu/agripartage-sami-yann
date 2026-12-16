# Règles de gestion déduites (D) – Choix retenus et justifications

Dans le [dictionnaire des données](dictionnaire_des_donnees.md#2-r%C3%A8gles-de-gestion), six règles marquées **(D)** ont été déduites des documents A à E et de l'entretien initial, et restent à faire valider formellement par **M. Lacotte** et **Mme Marcoux**.

Ce document consigne l'hypothèse retenue pour chacune d'elles, sa justification métier et sa vérification dans le code Java de l'application.

## Synthèse

| Règle | Sujet | Choix retenu | Implémentation principale |
|---|---|---|---|
| **RG13 (D)** | Matériel réformé | Réforme définitive ; bloque toute nouvelle réservation/bon, préserve l'historique | `Materiel.setEtat`, `Materiel.verifierUtilisable`, `Reservation.confirmer` |
| **RG26 (D)** | Réservation annulée | Double verrou : impossible de lier un bon à une réservation annulée (ou non confirmée), et impossible d'annuler si un bon existe | `Reservation.annuler`, `BonTravail.verifierReservation` |
| **RG32 (D)** | Bon rattaché à une réservation | Même matériel, même exploitation, et `date_bon` comprise entre `debut.toLocalDate()` et `fin.toLocalDate()` inclus | `BonTravail.verifierReservation` |
| **RG35 (D)** | Heures chauffeur vs heures moteur | `heures_chauffeur <= compteur_retour - compteur_depart` (égalité acceptée) sur automoteur ; sans objet sur outil attelé | `BonTravail.verifierHeuresChauffeurSousHeuresMoteur` |
| **RG37 (D)** | Poste du chauffeur sur un bon | Seul `CHAUFFEUR_MECANICIEN` peut conduire sur un bon ; les deux postes interviennent en atelier | `Salarie.peutConduire`, `BonTravail.affecterChauffeur` |
| **RG44 (D)** | Stock des pièces | Refus strict de tout prélèvement rendant le stock négatif (stock à `0` autorisé) ; restitution au retrait/suppression | `Piece.preleverStock`, `Intervention.utiliserPiece` / `retirerPiece` |

---

## 1. RG13 (D) — Matériel réformé non réservable et non utilisable

> *« Un matériel réformé ne peut plus être réservé ni utilisé. »*

- **Alternatives envisagées** :
  1. Autoriser la réintégration d'un matériel réformé s'il a été marqué réformé par erreur.
  2. Rendre la réforme définitive et bloquer uniquement les *nouvelles* réservations et *nouveaux* bons, tout en conservant les données historiques.
- **Hypothèse retenue et justification** :
  Dans la CUMA, « réformé » signifie matériel vendu ou mis au rebut (document de cadrage initial : *« réformé quand on le revend »*). Il ne doit donc plus jamais revenir à l'état disponible, ni être réservé ou sorti sur un bon de travail. En revanche, les anciens bons, factures et interventions passés doivent rester intacts (et les bons antérieurs encore non facturés doivent pouvoir être facturés), et les états temporaires `EN_PANNE` / `EN_REVISION` ne bloquent que la *confirmation* d'une réservation (et non sa demande ni l'ouverture d'une fiche d'atelier).
- **Vérification dans le code** :
  - `Materiel.setEtat(EtatMateriel)` lève `IllegalStateException` (HTTP 409) si le matériel est déjà `REFORME` et qu'on tente de changer son état.
  - `Materiel.verifierUtilisable()` lève `IllegalStateException` si `estReforme()` est vrai ; cette méthode est appelée à la création de `Reservation` et de `BonTravail`.
  - `Reservation.confirmer(Personne)` exige `materiel.estDisponible()` (refuse donc `REFORME`, `EN_PANNE` et `EN_REVISION`).
  - Tests : `MaterielTest`, `ReservationTest`, `BonTravailTest`.

---

## 2. RG26 (D) — Réservation annulée sans bon de travail

> *« Une réservation annulée ne donne lieu à aucun bon. »*

- **Alternatives envisagées** :
  1. Bloquer uniquement la création d'un bon pointant vers une réservation annulée.
  2. Appliquer un contrôle bidirectionnel : interdire aussi d'annuler une réservation ayant déjà donné lieu à un bon (ainsi que le rattachement à une réservation encore simplement `DEMANDEE`).
- **Hypothèse retenue et justification** :
  Un bon de travail représente une utilisation *réelle* (RG27). Autoriser l'annulation d'une réservation après saisie d'un bon créerait une incohérence entre le planning et la facturation. De même, rattacher un bon à une réservation non confirmée contournerait l'accord du responsable du matériel (RG24). Les bons saisis sans réservation (dépannage le jour même) restent autorisés avec `num_reservation = null` (RG31).
- **Vérification dans le code** :
  - `BonTravail.verifierReservation(Reservation, LocalDate)` refuse `EtatReservation.ANNULEE` et tout état différent de `EtatReservation.CONFIRMEE` (`IllegalStateException`, HTTP 409).
  - `Reservation.annuler()` vérifie `!bons.isEmpty()` et lève `IllegalStateException` si un bon est déjà rattaché.
  - Tests : `ReservationTest`, `BonTravailTest`.

---

## 3. RG32 (D) — Cohérence matériel, exploitation et date entre bon et réservation

> *« Si un bon a une réservation : même matériel et date dans la période réservée. »*

- **Alternatives envisagées** :
  1. Vérifier uniquement que la date du bon est comprise entre `debut` et `fin`.
  2. Exiger aussi le même matériel et la même exploitation, avec comparaison sur les dates calendaires (`LocalDate`) bornes incluses.
- **Hypothèse retenue et justification** :
  Le bon de travail porte une `LocalDate` (`date_bon`, précision au jour) alors que la réservation porte deux `LocalDateTime` (`debut_reservation`, `fin_reservation`). Par exemple, pour `R-0387` (`13/08 07:00 → 14/08 20:00`), le bon `0412` est daté du `14/08` (jour de fin). Comparer `date_bon` à `[debut.toLocalDate(), fin.toLocalDate()]` bornes incluses est donc indispensable. De plus, vérifier le même matériel et la même exploitation entre demandeur et rédacteur garantit qu'un bon n'est pas rattaché par erreur à la réservation d'un autre adhérent ou d'une autre machine.
- **Vérification dans le code** :
  - `BonTravail.verifierReservation(Reservation, LocalDate)` vérifie dans l'ordre : statut `CONFIRMEE`, même matériel (`materiel.equals(candidate.getMateriel())`), `!date.isBefore(debut.toLocalDate()) && !date.isAfter(fin.toLocalDate())`, et même SIRET d'exploitation entre le rédacteur et le demandeur.
  - Tests : `BonTravailTest`.

---

## 4. RG35 (D) — Plafond des heures chauffeur par les heures moteur

> *« Les heures chauffeur ne dépassent pas les heures moteur du bon. »*

- **Alternatives envisagées** :
  1. Imposer l'égalité stricte `heures_chauffeur == compteur_retour - compteur_depart`.
  2. Imposer `heures_chauffeur <= compteur_retour - compteur_depart` sur les automoteurs, et ne pas appliquer ce plafond sur les outils attelés (dépourvus de compteur horaire).
- **Hypothèse retenue et justification** :
  Dans le document C/E, `heures_chauffeur` vaut `8,5 h` et `2323,0 - 2314,5 = 8,5 h` (égalité). Cependant, la note d'anomalie n° 3 du dictionnaire précise que le chauffeur peut ne pas conduire pendant toute la durée moteur (ou inversement que des temps d'arrêt peuvent être déduits), d'où la conservation de la colonne `heures_chauffeur`. L'inégalité `<=` (égalité incluse) répond exactement à ce besoin. Pour un outil attelé sans compteur (`heuresMoteur() == null`), seul `heures_chauffeur > 0` (RG33) s'applique.
- **Vérification dans le code** :
  - `BonTravail.verifierHeuresChauffeurSousHeuresMoteur(heures, heuresMoteur)` compare `heures` à `heuresMoteur` quand `heuresMoteur != null`, aussi bien à l'affectation du chauffeur qu'à la modification des compteurs (`modifierRealisation`).
  - Tests : `BonTravailTest`.

---

## 5. RG37 (D) — Habilitation à conduire sur un bon de travail

> *« Seul un chauffeur-mécanicien peut être chauffeur sur un bon. »*

- **Alternatives envisagées** :
  1. Autoriser n'importe quel salarié de la CUMA à être chauffeur sur un bon.
  2. Réserver la conduite sur bon de travail au poste `chauffeur-mécanicien` (`CHAUFFEUR_MECANICIEN`), tout en autorisant les deux postes (`CHAUFFEUR_MECANICIEN` et `MECANICIEN_ATELIER`) sur les interventions d'atelier.
- **Hypothèse retenue et justification** :
  Les documents C, D et E distinguent clairement les deux postes : Thomas Brousse (`S02`, chauffeur-mécanicien) intervient comme chauffeur sur le bon `0412`, tandis que Kévin Faure (`S03`, mécanicien d'atelier) intervient sur la fiche d'atelier `A-2026-087`. Bloquer un mécanicien d'atelier en tant que chauffeur évite les erreurs de saisie de main-d'œuvre tout en laissant les deux profils intervenir en atelier (RG38).
- **Vérification dans le code** :
  - `Salarie.peutConduire()` retourne `poste == Poste.CHAUFFEUR_MECANICIEN`.
  - `BonTravail.affecterChauffeur(Salarie, BigDecimal)` lève `IllegalArgumentException` (HTTP 400) si `!salarie.peutConduire()`.
  - `Intervention` accepte tout `Salarie` quel que soit son poste.
  - Tests : `SalarieTest`, `SalarieControllerTest`, `BonTravailTest`, `InterventionTest`.

---

## 6. RG44 (D) — Décrémentation du stock sans passage en négatif

> *« Le stock baisse de la quantité utilisée et ne devient jamais négatif. »*

- **Alternatives envisagées** :
  1. Autoriser un stock négatif temporaire (saisie en retard des bons de livraison fournisseur).
  2. Interdire strictement tout stock négatif (refus dès qu'on prélève plus que le disponible) et restituer le stock lors du retrait d'une pièce ou de la suppression d'une intervention.
- **Hypothèse retenue et justification** :
  L'anomalie n° 4 des documents d'analyse demande explicitement `CHECK (quantite_stock >= 0)`. Refuser un prélèvement supérieur au stock disponible (HTTP 409) garantit la cohérence de l'inventaire et signale immédiatement un oubli de réapprovisionnement avant de clôturer la fiche d'atelier. En contrepartie, modifier à la baisse la quantité utilisée, retirer une pièce d'une fiche ou supprimer une fiche recrédite automatiquement le stock.
- **Vérification dans le code** :
  - `Piece.setQuantiteStock(int)` refuse toute valeur `< 0` (`IllegalArgumentException`, HTTP 400).
  - `Piece.preleverStock(int)` vérifie `quantite > 0` puis `quantite <= quantiteStock` (`IllegalStateException`, HTTP 409) avant toute mutation.
  - `Intervention.utiliserPiece`, `modifierQuantitePiece`, `retirerPiece` et `retirerToutesLesPieces` maintiennent le stock synchronisé des deux côtés.
  - Tests : `PieceTest`, `PieceRepositoryTest`, `UtilisationPieceTest`, `InterventionServiceTest`, `InterventionRepositoryTest`.

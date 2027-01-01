# Guide utilisateur — AgriPartage

Ce guide présente l'utilisation de l'interface web d'**AgriPartage** (`http://localhost:8080`) et les fonctionnalités accessibles selon chacun des cinq rôles applicatifs.

---

## 1. Connexion et navigation générale

- **Connexion (`/connexion`)** : chaque utilisateur s'authentifie avec son identifiant et son mot de passe personnels. Toute page métier redirige vers `/connexion` si la session n'est pas ouverte.
- **Tableau de bord (`/`)** : après connexion, l'accueil affiche uniquement les indicateurs et raccourcis autorisés pour le rôle connecté (réservations du jour, matériels en panne, factures en retard).
- **Déconnexion** : le bouton **Se déconnecter** dans l'en-tête met fin à la session.
- **Pages et actions non autorisées** : si un utilisateur tente d'ouvrir un écran ou une ressource hors de son rôle ou d'une autre exploitation, l'application répond par un refus d'accès (`403`).

### Vue d'ensemble des droits par rôle

| Espace / Action | Adhérent | Responsable matériel | Trésorière | Mécanicien | Administrateur |
| --- | :---: | :---: | :---: | :---: | :---: |
| Parc matériel (`/materiels`) — consultation | Oui | Oui | Oui | Oui | Oui |
| Parc matériel — création / modification / suppression | Non | Oui | Non | Non | Oui |
| État d'un matériel (`/materiels/*/etat`) | Non | Oui | Non | Oui | Oui |
| Exploitations (`/exploitations`) — consultation | Sa propre exploitation | Sa propre exploitation | Toutes | Non | Toutes |
| Réservations (`/reservations`) — demande / modif / annulation | Son exploitation | Son exploitation (+ ses matériels) | Non (API GET oui) | Non | Oui |
| Réservations — confirmation (**RG24**) | Non | Uniquement ses matériels | Non | Non | Oui |
| Bons de travail (`/bons-travail`) — consultation | Son exploitation | Son exploitation (+ ses matériels) | Tous | Tous | Tous |
| Bons de travail — saisie / modification | Son exploitation | Son exploitation (+ ses matériels) | Non | Tous | Oui |
| Atelier et pièces (`/interventions`, `/pieces`) | Non | Non | Non | Oui | Oui |
| Salariés (`/salaries`) | Non | Non | Lecture | Lecture | Lecture + gestion |
| Catégories et tarifs (`/categories`) | Non | Lecture | Lecture + gestion | Non | Lecture + gestion |
| Facturation (`/factures`) — consultation (**RG6**) | Représentant uniquement (son exploitation) | Représentant uniquement (son exploitation) | Toutes | Non | Toutes |
| Facturation — génération mensuelle et paiement | Non | Non | Oui | Non | Oui |
| Comptes utilisateurs (`/api/comptes`) | Non | Non | Non | Non | Oui |

---

## 2. Parcours par rôle

### `ADHERENT` — Membre d'une exploitation adhérente

L'adhérent gère les besoins de **son exploitation uniquement** :

1. **Consulter son exploitation (`/exploitations`)** : visualiser les coordonnées et les associés rattachés à son exploitation.
2. **Consulter le parc matériel (`/materiels`)** : voir les équipements disponibles, leur état et leurs caractéristiques techniques.
3. **Demander ou ajuster une réservation (`/reservations`)** :
   - consulter les réservations de son exploitation et détecter les éventuels conflits horaires sur un matériel ;
   - créer une demande de réservation (`/reservations/nouvelle`) pour une personne de son exploitation ;
   - modifier les dates d'une réservation encore au statut *demandée* ou l'annuler.
4. **Saisir un bon de travail (`/bons-travail`)** :
   - après utilisation d'un matériel, déclarer la quantité réalisée (heures, hectares ou jours selon la catégorie), les compteurs départ/retour pour un automoteur et, le cas échéant, le chauffeur et ses heures ;
   - consulter et corriger les bons de son exploitation tant qu'ils ne sont pas facturés.
5. **Consulter les factures (`/factures`, règle RG6)** :
   - **si l'adhérent est désigné représentant de son exploitation** : accès en lecture aux factures de son exploitation, au détail des lignes et aux échéances ;
   - **sinon** : aucune facture n'est visible (l'accès direct aux factures renvoie un refus `403`).

---

### `RESPONSABLE_MATERIEL` — Bénévole responsable d'un ou plusieurs matériels

En plus des actions d'un adhérent pour sa propre exploitation, le responsable matériel assure le suivi des machines dont il a la charge :

1. **Gérer le parc matériel (`/materiels`)** :
   - créer une nouvelle fiche matériel (`/materiels/nouveau`, automoteur ou outil attelé), modifier ses caractéristiques et faire évoluer son état (`DISPONIBLE`, `EN_REVISION`, `EN_PANNE`, `REFORME`).
2. **Consulter les catégories et tarifs (`/categories`)** : vérifier les unités de facturation et tarifs annuels appliqués aux matériels.
3. **Confirmer les réservations de ses matériels (`/reservations`, règle RG24)** :
   - visualiser les demandes de réservation portant sur les matériels dont il est responsable, même lorsqu'elles émanent d'autres exploitations ;
   - sur la fiche d'une réservation *demandée* (`/reservations/{num}`), le panneau **Confirmation par le responsable du matériel** permet de valider le créneau ; seuls le responsable du matériel concerné et l'administrateur sont autorisés à confirmer.
4. **Suivre les bons de travail de ses matériels (`/bons-travail`)** : consulter et modifier les bons saisis sur les machines dont il est responsable.

---

### `TRESORIERE` — Gestion financière et facturation

La trésorière pilote les tarifs, les coûts horaires et la facturation de l'ensemble de la CUMA :

1. **Gérer les catégories et tarifs annuels (`/categories`)** : créer des catégories de matériel et ajouter les tarifs par année d'exercice.
2. **Consulter les salariés et leurs taux horaires (`/salaries`)**, les exploitations (`/exploitations`) et le parc matériel (`/materiels`).
3. **Consulter les bons de travail (`/bons-travail`)** : vérifier les quantités réalisées, les heures chauffeur et identifier les bons en attente de facturation.
4. **Générer et suivre les factures (`/factures`, `/factures/generation`)** :
   - générer la facture mensuelle d'une exploitation pour un mois donné (regroupement automatique des bons non facturés du mois et des éventuelles franchises d'interventions après casse) ;
   - suivre les retards de paiement sur l'onglet dédié et enregistrer les règlements reçus (`/factures/{num}/paiement`).

---

### `MECANICIEN` — Salarié d'atelier et entretien

Le mécanicien gère la maintenance du parc matériel et les pièces détachées :

1. **Gérer le stock de pièces (`/pieces`)** : consulter les références, ajouter des pièces et ajuster les stocks.
2. **Tenir le carnet d'atelier (`/interventions`)** :
   - enregistrer les interventions d'entretien préventif, de réparation de panne ou de réparation après casse (avec rattachement au bon de travail concerné et montant éventuel de franchise) ;
   - imputer les pièces consommées sur chaque intervention.
3. **Mettre à jour l'état du matériel (`/materiels`)** : passer un matériel en révision, en panne ou de nouveau disponible suite à une intervention.
4. **Consulter et saisir des bons de travail (`/bons-travail`)** ainsi que consulter l'annuaire des salariés (`/salaries`).

---

### `ADMINISTRATEUR` — Administration complète de la CUMA

L'administrateur dispose de tous les droits métier et assure l'administration des référentiels et des comptes :

1. **Gérer les comptes applicatifs (`/api/comptes`)** : créer des comptes pour les personnes des exploitations et les salariés, et attribuer les rôles.
2. **Gérer les référentiels** : création et modification des exploitations (`/exploitations`), des personnes associées (dont la désignation du représentant unique par exploitation, **RG5**) et des salariés (`/salaries` et taux horaires).
3. **Superviser l'ensemble des modules** : matériel, réservations (y compris confirmation), bons de travail, atelier, catégories/tarifs et facturation sur toutes les exploitations.

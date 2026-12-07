# AgriPartage – gestion des cas particuliers par le modèle

## 1. Deux familles de matériel (spécialisation / héritage)

- **MCD**
  - entité mère MATERIEL : num_inventaire, designation, marque, modele, date_achat, prix_achat, etat_materiel
  - entités filles AUTOMOTEUR : puissance_ch, compteur_horaire, immatriculation
  - entité fille OUTIL_ATTELE : largeur_travail_m, puissance_min_ch
  - héritage **XT** = partition : exclusion + totalité → tout matériel = automoteur OU outil attelé, jamais les deux
- **MLD**
  - `MATERIEL(num_inventaire, …, #id_categorie, #id_personne)`
  - `AUTOMOTEUR(#num_inventaire, puissance_ch, compteur_horaire, immatriculation)`
  - `OUTIL_ATTELE(#num_inventaire, largeur_travail_m, puissance_min_ch)`
  - num_inventaire = clé primaire + clé étrangère vers MATERIEL
- **Apports**
  - aucune colonne vide (pas de largeur pour un tracteur, pas de compteur pour une charrue)
  - NOT NULL possible sur les propriétés propres à chaque famille
  - réservations, bons, interventions → toujours liés à MATERIEL, quelle que soit la famille
- **Exemple** : MOI-01 Moissonneuse New Holland CX5.80 → MATERIEL + AUTOMOTEUR (compteur 2 323,0 h)
- **À coder** : exclusivité (un num_inventaire absent d'une des deux tables filles) → déclencheur

## 2. Représentant de l'exploitation et responsable du matériel

- **Représentant**
  - association REPRESENTER : EXPLOITATION (1,1) — PERSONNE (0,1)
  - distincte de TRAVAILLER : PERSONNE (1,1) — EXPLOITATION (1,n)
  - MLD : `EXPLOITATION(siret, …, #id_personne)` → id_personne NOT NULL + UNIQUE
  - 1 seul représentant par exploitation ; une personne représente au plus 1 exploitation
  - destinataire des factures : FACTURE → EXPLOITATION → représentant
  - exemple : GAEC des Trois Chênes → Jean Peyrat (facture 2026-0214)
  - à coder : représentant ∈ personnes de l'exploitation → déclencheur ou clé étrangère composée (siret, id_personne)
- **Responsable du matériel**
  - association ETRE_RESPONSABLE : MATERIEL (1,1) — PERSONNE (0,n)
  - MLD : `MATERIEL(…, #id_personne)` NOT NULL
  - 1 responsable par matériel ; 0 à n matériels par personne
  - rôle utilisé pour la confirmation des réservations
  - à coder : seul le responsable confirme → méthode métier `confirmer()`

## 3. Bon de travail sans réservation / réservation donnant plusieurs bons

- **MCD**
  - association DECOULER_DE : BON_TRAVAIL (0,1) — RESERVATION (0,n)
  - 0 côté bon → bon sans réservation (dépannage d'un voisin le jour même)
  - n côté réservation → plusieurs bons (réservation de 3 jours = 1 bon par jour)
- **MLD**
  - `BON_TRAVAIL(num_bon, …, #num_reservation)` → num_reservation **NULL autorisé**
- **Indépendance du bon**
  - clés étrangères propres : num_inventaire (CONCERNER), id_personne (REMPLIR)
  - matériel et exploitation connus même sans réservation
- **Exemples**
  - bon 0412 → réservation R-0387
  - bon sans réservation → num_reservation NULL
- **À coder (déclencheur)**
  - même matériel que la réservation
  - date_bon ∈ [debut_reservation ; fin_reservation]
  - réservation au statut « confirmée », jamais « annulée »

## 4. Quantité de pièces utilisée par intervention

- **MCD**
  - association porteuse UTILISER : INTERVENTION (0,n) — PIECE (0,n)
  - propriétés portées : quantite_utilisee, prix_unitaire_applique
- **MLD**
  - `UTILISER(#num_fiche_atelier, #ref_fournisseur, quantite_utilisee, prix_unitaire_applique)`
  - clé primaire composée → 1 ligne par couple (intervention, pièce)
- **Pourquoi prix_unitaire_applique**
  - prix figé au jour de l'intervention
  - coût d'entretien annuel juste, même après changement du prix catalogue
- **Exemple** : fiche A-2026-087
  - 84455012 courroie × 1 à 186,40 €
  - GR-400 cartouche de graisse × 2 à 9,80 €
  - coût pièces = 206,00 €
- **Données calculées**
  - cout_pieces_intervention = Σ (quantite_utilisee × prix_unitaire_applique)
  - cout_entretien_annuel_materiel = Σ (pièces + main-d'œuvre) des interventions de l'année
- **À coder** : copie du prix + baisse du stock + `CHECK (quantite_stock >= 0)` → déclencheur

## 5. Casse → bon de travail → facture

- **Casse → bon**
  - association PROVOQUER : INTERVENTION (0,1) — BON_TRAVAIL (0,n)
  - MLD : `INTERVENTION(…, #num_bon)` NULL autorisé
  - renseigné uniquement pour type_intervention = « réparation après casse »
  - montant_franchise porté par INTERVENTION
- **Bon → facture**
  - association FACTURER : BON_TRAVAIL (0,1) — FACTURE (1,n)
  - MLD : `BON_TRAVAIL(…, #num_facture)` → 1 seule facture par bon
- **Franchise → facture**
  - aucun lien stocké
  - chemin : INTERVENTION → num_bon → BON_TRAVAIL → num_facture → FACTURE
  - franchise ajoutée sur la facture du mois du bon concerné
- **Exemple**
  - bon 0412 (14/08) → fiche A-2026-087 (16/08, casse, 150,00 €) → facture 2026-0214
- **À coder**
  - `CHECK` : casse ⇔ num_bon et montant_franchise renseignés
  - méthode métier `genererFacture()` : bons du mois + franchises des casses liées

## 6. Recalcul d'une facture avec les tarifs de l'année concernée

- **Tarif de catégorie**
  - entité ANNEE + association TARIFER : CATEGORIE (0,n) — ANNEE (0,n), propriété prix_unitaire_tarif
  - MLD : `TARIFER(#id_categorie, #annee, prix_unitaire_tarif)`
  - 1 tarif par catégorie et par année, anciens tarifs conservés
- **Taux du chauffeur**
  - association ETRE_PAYE : SALARIE (1,n) — ANNEE (0,n), propriété taux_horaire
  - MLD : `ETRE_PAYE(#matricule, #annee, taux_horaire)`
- **TVA** : taux_tva stocké sur FACTURE
- **Recalcul**
  - tarif recherché par (catégorie du matériel, année de date_bon)
  - taux recherché par (matricule du chauffeur, année de date_bon)
  - montant_bon = quantite_realisee × prix_unitaire_tarif + heures_chauffeur × taux_horaire
  - total HT = Σ montant_bon + Σ franchises ; TTC = HT × (1 + taux_tva / 100)
- **Exemple**
  - moissonneuse 2025 : 132,00 €/ha ; 2026 : 138,00 €/ha
  - facture 2026-0214 : 18,5 ha × 138,00 = 2 553,00 € ; contestée en 2027 → toujours 138,00 €
- **À coder** : méthode métier `recalculerFacture(num_facture)`, jamais de prix lu dans la catégorie seule

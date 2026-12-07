# Données calculées, synonymes et anomalies

## 1. Données calculées

| Code | Libellé | Type | Règle de calcul | Exemple (documents) |
|---|---|---|---|---|
| date_echeance | Date d'échéance de la facture | DATE | date_emission + 30 jours | 05/09 → 05/10/2026 |
| est_en_retard | Retard de paiement | BOOLEAN | date_paiement IS NULL ET date du jour > date_echeance | FALSE |
| heures_compteur_bon | Heures moteur consommées sur un bon | DECIMAL(8,1) | compteur_retour − compteur_depart | 2323,0 − 2314,5 = 8,5 h |
| montant_utilisation_bon | Montant HT de l'utilisation | DECIMAL(10,2) | quantite_realisee × prix_unitaire_tarif (catégorie, **année de date_bon**) | 18,5 × 138,00 = 2 553,00 € |
| montant_chauffeur_bon | Montant HT de la main-d'œuvre chauffeur | DECIMAL(10,2) | heures_chauffeur × taux_horaire du salarié | 8,5 × 31,00 = 263,50 € |
| montant_bon | Montant HT total du bon | DECIMAL(10,2) | montant_utilisation_bon + montant_chauffeur_bon | 2 816,50 € |
| total_franchises_facture | Total des franchises de casse du mois | DECIMAL(10,2) | Σ montant_franchise des interventions « casse » liées aux bons de la facture | 150,00 € |
| total_ht_facture | Total HT de la facture | DECIMAL(10,2) | Σ montant_bon des bons du mois + total_franchises_facture | 138 + 2 553 + 263,50 + 150 = 3 104,50 € |
| montant_tva_facture | Montant de la TVA | DECIMAL(10,2) | total_ht_facture × taux_tva / 100 | 620,90 € |
| total_ttc_facture | Total TTC de la facture | DECIMAL(10,2) | total_ht_facture + montant_tva_facture | 3 725,40 € |
| cout_pieces_intervention | Coût des pièces d'une intervention | DECIMAL(10,2) | Σ (quantite_utilisee × prix_unitaire_applique) | 186,40 + 2 × 9,80 = 206,00 € |
| cout_main_oeuvre_intervention | Coût de main-d'œuvre d'une intervention | DECIMAL(10,2) | duree_intervention_h × taux_horaire du mécanicien | 3,5 h × taux de S03 |
| cout_entretien_annuel_materiel | Coût d'entretien annuel d'un matériel | DECIMAL(12,2) | Σ (cout_pieces + cout_main_oeuvre) des interventions de l'année | |
| compteur_horaire (mise à jour) | Compteur actuel de l'automoteur | DECIMAL(8,1) | Dernier compteur_retour saisi | 2323,0 |
| sequentiel_facture | Partie NNNN du numéro de facture | INT | Max du séquentiel de l'année + 1 | 214 |
| duree_reservation | Durée réservée (en heures) | DECIMAL(6,2) | fin_reservation − debut_reservation | 37 h (MOI-01, 13/08 07:00 → 14/08 20:00) |

> Les lignes de la facture (document E) ne sont pas stockées : elles sont reconstituées à partir des bons du mois (une ligne matériel, plus une ligne chauffeur s'il y en a un) et des franchises.

## 2. Synonymes et polysèmes

### 2.1 Synonymes éliminés

Un synonyme est une donnée qui apparaît sous plusieurs noms différents mais qui a la même signification. Elle n'est gardée qu'une seule fois, sous le nom retenu.

| Donnée retenue | Synonyme(s) éliminé(s) | Source | Justification |
|---|---|---|---|
| siret | « SIRET » | C | Même identifiant d'exploitation (812 345 678 00019) |
| raison_sociale | « Exploitation » | B, C | Même nom d'exploitation (GAEC des Trois Chênes) |
| raison_sociale | « Destinataire » | E | La facture est adressée à l'exploitation |
| nom_personne, prenom_personne | « Demandé par » | B | Personne qui fait la réservation (J. Peyrat) |
| nom_personne, prenom_personne | « Rempli par » | C | Personne qui remplit le bon (Jean Peyrat) |
| nom_personne, prenom_personne | « à l'attention de » | E | Le représentant, qui est aussi une personne (Jean Peyrat) |
| libelle_categorie | « Catégorie » | A | Libellé de la catégorie de matériel |
| libelle_categorie | « Désignation » sur une ligne de facture | E | « Moissonneuse », « Télescopique » : c'est le libellé de la catégorie |
| num_inventaire | « Matériel » (partie MOI-01) | B, C, D | Même numéro d'inventaire |
| num_inventaire | « MOI-01 », « TEL-02 » dans la désignation | E | Même numéro d'inventaire |
| unite_facturation | « Unité » | A | heure, hectare, jour |
| unite_facturation | Unité de la colonne « Quantité » (h, ha) | E | Unité de la catégorie, pas une donnée à part |
| prix_unitaire_tarif | « Tarif 2025 (€ HT) », « Tarif 2026 (€ HT) » | A | Une seule donnée prix, que l'année distingue (annee_tarif) |
| prix_unitaire_tarif | « Prix unitaire HT » sur une ligne matériel | E | 138,00 € = tarif 2026 de la moissonneuse |
| annee_tarif | Année contenue dans « Tarif 2025 », « Tarif 2026 » | A | L'année est une donnée, pas une partie du nom de colonne |
| num_reservation | « Réservation » | C | R-0387 |
| debut_reservation | « Début » | B | Date et heure de début |
| fin_reservation | « Fin » | B | Date et heure de fin |
| statut_reservation | « Statut » | B | Confirmée, Demandée, Annulée |
| num_bon | « Bon de travail n° » | C | 0412 |
| num_bon | « Bon » | E | 0412 sur la facture |
| num_bon | « suite au bon 0412 » | D | Lien entre la casse et le bon |
| date_bon | « Date » | C | 14/08/2026 |
| date_bon | « Date » sur une ligne de bon | E | 14/08, la date du bon recopiée |
| quantite_realisee | « Quantité réalisée » | C | 18,5 ha |
| quantite_realisee | « Quantité » sur une ligne matériel | E | 18,5 ha, la même valeur |
| compteur_depart, compteur_retour | « Compteur départ / retour » | C | Une rubrique qui regroupe deux données |
| commune_travail | « Commune » | C | Coussac-Bonneval |
| observations | « Observations » | C | |
| heures_chauffeur | « Chauffeur CUMA … — 8,5 h » | C | Nombre d'heures du chauffeur |
| heures_chauffeur | « Quantité » sur la ligne chauffeur | E | 8,5 h, la même valeur |
| matricule, nom_salarie, prenom_salarie | « Chauffeur CUMA » | C | Thomas Brousse (S02) |
| matricule, nom_salarie, prenom_salarie | « Chauffeur » sur la désignation | E | T. Brousse |
| matricule, nom_salarie, prenom_salarie | « Mécanicien » | D | Kévin Faure (S03) : salarié qui fait l'intervention |
| taux_horaire | « Prix unitaire HT » sur la ligne chauffeur | E | 31,00 € = taux horaire du salarié S02 |
| num_fiche_atelier | « Fiche d'atelier n° » | D | A-2026-087 |
| num_fiche_atelier | « fiche A-2026-087 » sur la ligne franchise | E | Même fiche |
| date_intervention | « Date » | D | 16/08/2026 |
| date_intervention | « Date » sur la ligne franchise | E | 16/08 |
| type_intervention | « Type » | D | Réparation après casse |
| duree_intervention_h | « Durée » | D | 3,5 h |
| description_intervention | « Description » | D | |
| montant_franchise | « Franchise casse », prix unitaire et montant | E | 150,00 € |
| ref_fournisseur | « réf. » | D | 84455012, GR-400 |
| libelle_piece | Libellé dans « Pièces » | D | Courroie, cartouche de graisse |
| quantite_utilisee | « 1 × », « 2 × » | D | Quantité de chaque pièce dans l'intervention |
| prix_unitaire_applique | Prix entre parenthèses | D | 186,40 €, 9,80 € |
| num_facture | « Facture n° » | E | 2026-0214 |
| date_emission | « émise le » | E | 05/09/2026 |
| statut_facture | « Statut » | E | payée |
| date_paiement | « le 28/09/2026 » | E | Date qui accompagne le statut « payée » |

> Les données calculées (montant HT d'une ligne, total HT, TVA, total TTC, date d'échéance) ne sont pas des synonymes : elles sont éliminées pour une autre raison et figurent en section 1.

### 2.2 Polysèmes (même nom, données différentes)

Un polysème est un même nom employé pour des données différentes. On garde chaque donnée, mais sous un nom distinct.

| Nom ambigu | Données distinctes retenues | Sources |
|---|---|---|
| « Date » | date_bon, date_intervention, date_emission, date_paiement, date_demande, date_achat, date_adhesion, date_embauche | C, D, E, entretien |
| « Statut » | statut_reservation (demandée, confirmée, annulée) ; statut_facture (émise, payée, en retard) | B, E |
| « Type » | type_intervention (entretien, panne, casse) ; type_materiel (automoteur, outil attelé) | D, entretien |
| « Désignation » | designation du matériel (Moissonneuse) ; libellé d'une ligne de facture (calculé) | entretien, E |
| « Prix unitaire HT » | prix_unitaire_tarif (138,00 €) ; taux_horaire (31,00 €) ; montant_franchise (150,00 €) | E |
| « Quantité » | quantite_realisee ; heures_chauffeur ; quantite_utilisee ; quantite_stock | C, D, E, entretien |
| « Durée » / heures | duree_intervention_h ; heures_chauffeur ; heures_compteur_bon (calculée) | C, D |
| « Compteur » | compteur_depart ; compteur_retour ; compteur_horaire du matériel | C, entretien |
| « Matériel » | Rubrique composée de num_inventaire + designation + marque + modele (donnée composée, pas une donnée unique) | B, C, D |
| « Adhérent » | L'exploitation (raison_sociale, siret) ; la personne (nom, prénom) | entretien |
| « Prix » | prix_achat du matériel ; prix_unitaire_piece ; prix_unitaire_tarif | entretien, A, D |

## 3. Anomalies relevées dans les données existantes

Pour chaque anomalie : ce que le modèle (MCD/MLD) empêche seul, et la règle à coder en plus (contrainte, méthode métier, TRIGGER).

| # | Document | Anomalie | Conséquence pour le modèle | Le modèle seul l'empêche ? | Règle à coder |
|---|---|---|---|---|---|
| 1 | B | MOI-01 a deux réservations **confirmées** qui se chevauchent : GAEC des Trois Chênes jusqu'au 14/08 20:00 et EARL Mazaud à partir du 14/08 14:00. | Contrôle de non-chevauchement obligatoire à la confirmation. | **Non** : PORTER_SUR (1,1 / 0,n) accepte plusieurs réservations par matériel, sans regarder les dates. | **TRIGGER** `BEFORE INSERT/UPDATE` sur RESERVATION : si statut = 'confirmée', refuser s'il existe une autre réservation confirmée sur le même num_inventaire avec `debut < NEW.fin AND fin > NEW.debut`. **Méthode métier** `confirmer()` : fait ce contrôle et vérifie que celui qui confirme est le responsable du matériel. |
| 2 | B / C | Le planning n'affiche pas de numéro de réservation, alors que le bon en cite un (R-0387). | Il faut un identifiant de réservation stocké et visible. | **En partie** : num_reservation est l'identifiant ; la clé étrangère num_reservation (NULL autorisé) de BON_TRAVAIL oblige à citer une réservation qui existe. | **TRIGGER** sur BON_TRAVAIL si num_reservation est renseigné : même matériel que la réservation, date_bon comprise entre début et fin, réservation confirmée, personne de la même exploitation. Afficher le numéro dans le planning (interface). |
| 3 | C | Les heures du chauffeur (8,5 h) sont égales à la différence des compteurs. | heures_chauffeur reste stocké (le chauffeur peut ne pas conduire tout le temps). | **Non** : les trois valeurs sont stockées séparément et rien ne les relie. | **CHECK** : `compteur_retour >= compteur_depart` et `heures_chauffeur <= compteur_retour - compteur_depart`. **TRIGGER** : compteurs obligatoires seulement si le matériel est un AUTOMOTEUR ; compteur de départ au moins égal au dernier compteur de retour connu. |
| 4 | D | Les prix des pièces sont recopiés sur la fiche. | Prix figé dans l'association (prix_unitaire_applique). | **Oui** : prix_unitaire_applique dans UTILISER enregistre le prix au moment de l'intervention. | **TRIGGER** `BEFORE INSERT` sur UTILISER : copier PIECE.prix_unitaire_piece si aucun prix n'est saisi, puis retirer quantite_utilisee du stock, avec `CHECK (quantite_stock >= 0)`. |
| 5 | E | Le taux du chauffeur (31,00 €) est celui du salarié, pas un tarif de catégorie. | Il faut deux sources de prix : le tarif de la catégorie et le taux horaire du salarié. | **Oui** : TARIFER (catégorie, année) et ETRE_PAYE (salarié, année) sont séparés et gardent l'historique par année. | **TRIGGER** : le salarié de CONDUIRE a le poste « chauffeur-mécanicien » ; heures_chauffeur obligatoire si et seulement si un chauffeur est renseigné. **Méthode métier** `calculerMontantBon()` pour le montant. |
| 6 | E | La TVA et la date de paiement n'étaient pas citées dans l'entretien. | taux_tva et date_paiement ajoutés. | **Oui** pour le stockage : taux_tva et date_paiement existent dans FACTURE. | **CHECK** : `(statut_facture = 'payée') = (date_paiement IS NOT NULL)` et `date_paiement >= date_emission`. Statut « en retard » calculé (date du jour > échéance) par une **vue** ou une **tâche planifiée**. |

### Règles liées aux mêmes documents

| Règle | Le modèle seul l'empêche ? | Règle à coder |
|---|---|---|
| Un bon n'est facturé qu'une seule fois | **Oui** : FACTURER (0,1) devient une seule clé étrangère num_facture dans BON_TRAVAIL. | — |
| Les bons d'une facture appartiennent à l'exploitation et au mois de cette facture | **Non** | **TRIGGER** sur BON_TRAVAIL lors de l'affectation de num_facture. |
| Le représentant (Jean Peyrat) travaille pour l'exploitation qu'il représente | **Non** : REPRESENTER et TRAVAILLER sont deux clés étrangères indépendantes. | **TRIGGER**, ou clé étrangère composée (siret, id_personne) vers PERSONNE. |
| La franchise n'existe que pour une réparation après casse | **Non** | **CHECK** : `(type_intervention = 'réparation après casse') = (num_bon IS NOT NULL AND montant_franchise IS NOT NULL)`. |

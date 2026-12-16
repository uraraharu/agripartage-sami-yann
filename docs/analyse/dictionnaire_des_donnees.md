# Dictionnaire des données

Types utilisés : `INT`, `CHAR(n)`, `VARCHAR(n)`, `DECIMAL(p,s)`, `DATE`, `DATETIME`, `BOOLEAN`, `ENUM(...)`.
Les exemples proviennent des documents existants A (tarifs AG), B (planning du hangar), C (bon de travail), D (fiche d'atelier) et E (facture).

## 1. Données élémentaires (stockées)

### Exploitation (adhérent)
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| siret | Numéro SIRET de l'exploitation | CHAR(14) | Identifiant, unique, 14 chiffres sans espaces | 81234567800019 (C) |
| raison_sociale | Raison sociale | VARCHAR(100) | NOT NULL | GAEC des Trois Chênes (B, C, E) |
| forme_juridique | Forme juridique | ENUM('Individuelle','GAEC','EARL','SCEA') | NOT NULL | GAEC |
| adresse_exploitation | Adresse de l'exploitation | VARCHAR(200) | | |
| date_adhesion | Date d'adhésion à la CUMA | DATE | NOT NULL | |
| nb_parts_sociales | Nombre de parts sociales souscrites | INT | > 0 | |

### Personne (associé / utilisateur)
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| id_personne | Identifiant de la personne | INT | Identifiant (auto-incrément) | |
| nom_personne | Nom | VARCHAR(50) | NOT NULL | Peyrat (B, C, E) |
| prenom_personne | Prénom | VARCHAR(50) | NOT NULL | Jean |
| tel_portable | Téléphone portable | VARCHAR(15) | | |
| email_personne | Adresse mail | VARCHAR(100) | Format e-mail | |
| est_representant | Représentant de l'exploitation auprès de la CUMA | BOOLEAN | Un seul représentant par exploitation ; destinataire des factures | Jean Peyrat = TRUE (E) |

*Règle : une personne travaille pour une seule exploitation (ex. J. Peyrat et A. Peyrat, deux associés du GAEC des Trois Chênes).*

### Catégorie de matériel
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| id_categorie | Identifiant de la catégorie | INT | Identifiant | |
| libelle_categorie | Libellé de la catégorie | VARCHAR(50) | Unique | Tracteur 130 ch et plus, Charrue 4 corps (A) |
| unite_facturation | Unité de facturation | ENUM('heure','hectare','jour') | NOT NULL | hectare (A) |

### Tarif (historisé par année)
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| annee_tarif | Année d'application du tarif (vote AG de mars) | INT | Identifiant avec id_categorie | 2026 (A) |
| prix_unitaire_tarif | Prix HT par unité de facturation | DECIMAL(8,2) | > 0 | 138,00 (moissonneuse 2026) |

*Règle : un tarif par catégorie et par année ; c'est ce qui permet de recalculer une facture de l'année N-1 (ex. moissonneuse 132,00 € en 2025).*

### Matériel
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| num_inventaire | Numéro d'inventaire | VARCHAR(10) | Identifiant, format XXX-NN | MOI-01 (B, C, D) |
| designation | Désignation | VARCHAR(100) | NOT NULL | Moissonneuse |
| marque | Marque | VARCHAR(50) | | New Holland |
| modele | Modèle | VARCHAR(50) | | CX5.80 |
| date_achat | Date d'achat | DATE | | |
| prix_achat | Prix d'achat | DECIMAL(10,2) | ≥ 0 | |
| etat_materiel | État | ENUM('disponible','en panne','en révision','réformé') | NOT NULL | |
| type_materiel | Famille | ENUM('automoteur','outil attelé') | Spécialisation | |

**Automoteur** (spécialisation)
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| puissance_ch | Puissance en chevaux | INT | > 0 | |
| compteur_horaire | Compteur horaire actuel | DECIMAL(8,1) | ≥ 0 | 2323,0 (C) |
| immatriculation | Immatriculation | VARCHAR(10) | NULL autorisé, unique si renseignée | |

**Outil attelé** (spécialisation)
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| largeur_travail_m | Largeur de travail (m) | DECIMAL(5,2) | > 0 | |
| puissance_min_ch | Puissance minimale de tracteur requise (ch) | INT | > 0 | |

*Règle : chaque matériel a un responsable (une personne adhérente bénévole) ; une personne peut être responsable de plusieurs matériels.*

### Réservation
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| num_reservation | Numéro de la réservation | CHAR(6) | Identifiant, format R-NNNN | R-0387 (C) |
| date_demande | Date et heure de la demande | DATETIME | NOT NULL (règle du premier arrivé) | |
| debut_reservation | Date et heure de début | DATETIME | NOT NULL | 13/08/2026 07:00 (B) |
| fin_reservation | Date et heure de fin | DATETIME | > début | 14/08/2026 20:00 (B) |
| statut_reservation | Statut | ENUM('demandée','confirmée','annulée') | NOT NULL | Confirmée (B) |

*Règles : une réservation = un matériel + une personne demandeuse ; confirmée par le responsable du matériel ; deux réservations **confirmées** ne doivent jamais se chevaucher sur un même matériel.*

### Bon de travail
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| num_bon | Numéro du bon de travail | CHAR(4) | Identifiant, zéros à gauche conservés | 0412 (C) |
| date_bon | Date d'utilisation | DATE | NOT NULL | 14/08/2026 |
| quantite_realisee | Quantité réalisée (heures, hectares ou jours selon la catégorie) | DECIMAL(8,2) | > 0 | 18,5 (ha) |
| commune_travail | Commune où le travail a été réalisé | VARCHAR(60) | | Coussac-Bonneval |
| observations | Observations de l'adhérent | VARCHAR(500) | | Bruit au batteur en fin de journée, courroie abîmée |
| compteur_depart | Compteur horaire au départ | DECIMAL(8,1) | Automoteur uniquement | 2314,5 |
| compteur_retour | Compteur horaire au retour | DECIMAL(8,1) | Automoteur uniquement, ≥ compteur_depart | 2323,0 |
| heures_chauffeur | Heures facturées du salarié chauffeur | DECIMAL(5,2) | NULL si pas de chauffeur | 8,5 |

*Règles : rempli par une personne (ex. Jean Peyrat) ; réservation associée facultative (0 ou 1) ; une réservation peut donner plusieurs bons ; au plus un chauffeur salarié par bon ; un bon n'est facturé qu'une seule fois.*

### Salarié
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| matricule | Matricule | VARCHAR(5) | Identifiant, format SNN | S02 (C), S03 (D) |
| nom_salarie | Nom | VARCHAR(50) | NOT NULL | Brousse |
| prenom_salarie | Prénom | VARCHAR(50) | NOT NULL | Thomas |
| date_embauche | Date d'embauche | DATE | | |
| poste | Poste | ENUM('chauffeur-mécanicien','mécanicien d''atelier') | NOT NULL | |
| taux_horaire | Taux horaire de facturation HT | DECIMAL(6,2) | > 0 | 31,00 (E) |

### Intervention d'atelier (fiche d'atelier)
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| num_fiche_atelier | Numéro de la fiche d'atelier | VARCHAR(10) | Identifiant, format A-AAAA-NNN | A-2026-087 (D) |
| date_intervention | Date | DATE | NOT NULL | 16/08/2026 |
| type_intervention | Type | ENUM('entretien préventif','réparation de panne','réparation après casse') | NOT NULL | réparation après casse |
| duree_intervention_h | Durée en heures | DECIMAL(5,2) | > 0 | 3,5 |
| description_intervention | Description | VARCHAR(500) | | Remplacement de la courroie d'entraînement du batteur… |
| montant_franchise | Montant de la franchise de casse | DECIMAL(8,2) | Renseigné seulement si type = casse (règlement intérieur) | 150,00 (E) |

*Règles : un seul matériel, un seul salarié ; si casse → lien obligatoire vers le bon de travail concerné (ex. bon 0412).*

### Pièce
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| ref_fournisseur | Référence fournisseur | VARCHAR(30) | Identifiant | 84455012, GR-400 (D) |
| libelle_piece | Libellé | VARCHAR(100) | NOT NULL | Courroie, cartouche de graisse |
| prix_unitaire_piece | Prix unitaire HT actuel | DECIMAL(8,2) | ≥ 0 | 186,40 |
| quantite_stock | Quantité en stock | INT | ≥ 0 | |

**Utilisation d'une pièce dans une intervention** (association Intervention–Pièce)
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| quantite_utilisee | Quantité de la pièce utilisée | INT | > 0 | 2 (GR-400) |
| prix_unitaire_applique | Prix unitaire de la pièce au moment de l'intervention | DECIMAL(8,2) | ≥ 0 ; figé pour que le coût annuel reste juste si le prix catalogue change | 9,80 |

### Facture
| Code | Libellé | Type | Contraintes / Remarques | Exemple |
|---|---|---|---|---|
| num_facture | Numéro de facture | CHAR(9) | Identifiant, unique, format AAAA-NNNN | 2026-0214 (E) |
| date_emission | Date d'émission | DATE | NOT NULL | 05/09/2026 |
| mois_facture | Mois facturé | CHAR(7) | Format AAAA-MM ; une facture par exploitation et par mois | 2026-08 |
| taux_tva | Taux de TVA appliqué | DECIMAL(4,2) | Stocké pour pouvoir recalculer une ancienne facture | 20,00 |
| statut_facture | Statut | ENUM('émise','payée','en retard') | NOT NULL | payée |
| date_paiement | Date du paiement | DATE | NULL tant que non payée | 28/09/2026 |

> Données calculées, synonymes et anomalies : voir [donnees_calculees_synonymes_anomalies.md](donnees_calculees_synonymes_anomalies.md).

## 2. Règles de gestion

*Les règles marquées (D) sont des déductions, à faire valider par M. Lacotte et Mme Marcoux. Le détail des hypothèses retenues et leur vérification dans le code figurent dans [regles_deduites.md](regles_deduites.md).*

### Exploitations et personnes
- RG1 : Un adhérent est une exploitation, identifiée par son SIRET (14 chiffres, unique).
- RG2 : Une exploitation a une seule forme juridique : individuelle, GAEC, EARL ou SCEA.
- RG3 : À l'adhésion, une exploitation souscrit au moins une part sociale.
- RG4 : Une personne travaille pour une seule exploitation ; une exploitation compte une ou plusieurs personnes.
- RG5 : Chaque exploitation a exactement un représentant, choisi parmi ses personnes.
- RG6 : Les factures sont adressées au représentant de l'exploitation.

### Matériel et catégories
- RG7 : Un matériel est identifié par son numéro d'inventaire (format XXX-NN, unique).
- RG8 : Un matériel appartient à une seule catégorie ; une catégorie regroupe un ou plusieurs matériels.
- RG9 : Un matériel est soit un automoteur, soit un outil attelé, jamais les deux.
- RG10 : Un automoteur a une puissance et un compteur horaire ; l'immatriculation est facultative et unique si renseignée.
- RG11 : Un outil attelé a une largeur de travail et une puissance minimale de tracteur.
- RG12 : L'état d'un matériel est disponible, en panne, en révision ou réformé.
- RG13 (D) : Un matériel réformé ne peut plus être réservé ni utilisé.
- RG14 : Chaque matériel a un seul responsable (personne adhérente) ; une personne peut être responsable de 0 à n matériels.
- RG15 : Le compteur horaire d'un automoteur ne peut qu'augmenter.

### Tarifs
- RG16 : Le tarif dépend de la catégorie, pas du matériel.
- RG17 : Chaque catégorie a une seule unité de facturation : heure, hectare ou jour.
- RG18 : Les tarifs sont votés chaque année en AG (mars) : un tarif par catégorie et par année.
- RG19 : Les anciens tarifs sont conservés ; une facture se calcule avec le tarif de l'année de chaque bon.

### Réservations
- RG20 : Une réservation porte sur un seul matériel et est faite par une seule personne.
- RG21 : Une réservation a une date et heure de début et de fin ; la fin est après le début.
- RG22 : La date de la demande est enregistrée ; en cas de conflit, la plus ancienne est prioritaire.
- RG23 : Statuts : demandée → confirmée, ou annulée.
- RG24 : Seul le responsable du matériel confirme une réservation.
- RG25 : Deux réservations confirmées ne se chevauchent jamais sur le même matériel.
- RG26 (D) : Une réservation annulée ne donne lieu à aucun bon.

### Bons de travail
- RG27 : On facture les bons de travail (le réalisé), pas les réservations.
- RG28 : Un bon concerne un seul matériel, une date, et est rempli par une personne de l'exploitation facturée.
- RG29 : La quantité réalisée est strictement positive, dans l'unité de la catégorie du matériel.
- RG30 : Pour un automoteur, compteurs de départ et de retour obligatoires, retour ≥ départ.
- RG31 : Un bon est rattaché à 0 ou 1 réservation ; une réservation donne 0 à n bons.
- RG32 (D) : Si un bon a une réservation : même matériel et date dans la période réservée.
- RG33 : Au plus un chauffeur salarié par bon ; ses heures sont facturées à son taux horaire.
- RG34 : Le matériel avec chauffeur n'est proposé que pour l'ensilage et la moisson.
- RG35 (D) : Les heures chauffeur ne dépassent pas les heures moteur du bon.

### Salariés et atelier
- RG36 : Un salarié est identifié par son matricule et a un poste et un taux horaire de facturation.
- RG37 (D) : Seul un chauffeur-mécanicien peut être chauffeur sur un bon.
- RG38 : Une intervention porte sur un seul matériel et est faite par un seul salarié.
- RG39 : Types d'intervention : entretien préventif, réparation de panne, réparation après casse.
- RG40 : Une réparation après casse est rattachée au bon pendant lequel la casse a eu lieu.
- RG41 : Une casse entraîne une franchise à la charge de l'exploitation (règlement intérieur).
- RG42 : Une intervention utilise 0 à n pièces, chacune avec une quantité > 0.
- RG43 : Le prix d'une pièce est figé au jour de l'intervention.
- RG44 (D) : Le stock baisse de la quantité utilisée et ne devient jamais négatif.

### Facturation
- RG45 : Une facture par exploitation et par mois, regroupant tous les bons du mois.
- RG46 : Un bon n'est facturé qu'une seule fois.
- RG47 : Les franchises de casse du mois sont ajoutées à la facture du mois.
- RG48 : Numéro de facture unique, format AAAA-NNNN, numérotation remise à 0001 chaque année.
- RG49 : Échéance = date d'émission + 30 jours.
- RG50 : Statut émise, payée ou en retard (non payée après l'échéance).
- RG51 : Total TTC = total HT + TVA ; le taux de TVA est enregistré sur la facture.
- RG52 : Une facture payée a une date de paiement.

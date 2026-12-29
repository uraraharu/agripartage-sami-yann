-- Jeu de démonstration tiré des documents A (tarifs), B (planning), C (bon 0412),
-- D (fiche d'atelier A-2026-087) et E (facture 2026-0214).

-- Exploitations adhérentes (C, E)
INSERT INTO exploitation (siret, raison_sociale, forme_juridique, adresse_exploitation, date_adhesion, nb_parts_sociales)
VALUES ('81234567800019', 'GAEC des Trois Chênes', 'GAEC', '12 Route de Limoges, 87500 Coussac-Bonneval', '2020-03-15', 3),
       ('12345678900011', 'EARL Mazaud', 'EARL', '4 Chemin des Vergers, 87500 Saint-Yrieix-la-Perche', '2021-05-10', 2);

-- Personnes associées et représentants (B, C, E)
INSERT INTO personne (nom_personne, prenom_personne, tel_portable, email_personne, est_representant, siret)
VALUES ('Peyrat', 'Jean', '0612345678', 'jean.peyrat@gaec-trois-chenes.fr', TRUE, '81234567800019'),
       ('Peyrat', 'Alain', '0612345679', 'alain.peyrat@gaec-trois-chenes.fr', FALSE, '81234567800019'),
       ('Mazaud', 'Luc', '0698765432', 'luc.mazaud@earl-mazaud.fr', TRUE, '12345678900011');

-- Catégories de matériel et tarifs annuels (A)
INSERT INTO categorie (libelle_categorie, unite_facturation)
VALUES ('Moissonneuse', 'HECTARE'),
       ('Tracteur 130 ch et plus', 'HEURE'),
       ('Charrue 4 corps', 'HECTARE'),
       ('Broyeur', 'HEURE');

INSERT INTO tarif (id_categorie, annee_tarif, prix_unitaire_tarif)
VALUES ((SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Moissonneuse'), 2025, 132.00),
       ((SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Moissonneuse'), 2026, 138.00),
       ((SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Tracteur 130 ch et plus'), 2025, 26.00),
       ((SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Tracteur 130 ch et plus'), 2026, 28.00),
       ((SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Charrue 4 corps'), 2025, 32.00),
       ((SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Charrue 4 corps'), 2026, 35.00),
       ((SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Broyeur'), 2026, 46.00);

-- Salariés de la CUMA et taux horaires (C, D, E)
INSERT INTO salarie (matricule, nom_salarie, prenom_salarie, date_embauche, poste)
VALUES ('S02', 'Brousse', 'Thomas', '2022-04-01', 'CHAUFFEUR_MECANICIEN'),
       ('S03', 'Lacour', 'Marc', '2019-09-01', 'MECANICIEN_ATELIER');

INSERT INTO taux_horaire (matricule, annee, taux_horaire)
VALUES ('S02', 2025, 29.50),
       ('S02', 2026, 31.00),
       ('S03', 2025, 33.00),
       ('S03', 2026, 35.00);

-- Matériel du parc : automoteurs et outils attelés (B, C, D)
INSERT INTO materiel (num_inventaire, type_materiel, designation, marque, modele, date_achat, prix_achat, etat_materiel, id_categorie, id_personne)
VALUES ('MOI-01', 'AUTOMOTEUR', 'Moissonneuse', 'New Holland', 'CX5.80', '2021-06-15', 245000.00, 'DISPONIBLE',
        (SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Moissonneuse'),
        (SELECT id_personne FROM personne WHERE email_personne = 'luc.mazaud@earl-mazaud.fr')),
       ('TRA-01', 'AUTOMOTEUR', 'Tracteur 145 ch', 'John Deere', '6145M', '2023-02-10', 118000.00, 'DISPONIBLE',
        (SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Tracteur 130 ch et plus'),
        (SELECT id_personne FROM personne WHERE email_personne = 'jean.peyrat@gaec-trois-chenes.fr')),
       ('CHA-01', 'OUTIL_ATTELE', 'Charrue 4 corps', 'Kuhn', 'Master 113', '2022-09-20', 18500.00, 'DISPONIBLE',
        (SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Charrue 4 corps'),
        (SELECT id_personne FROM personne WHERE email_personne = 'jean.peyrat@gaec-trois-chenes.fr')),
       ('BRO-01', 'OUTIL_ATTELE', 'Broyeur', 'Kuhn', 'BP 280', '2024-03-05', 14200.00, 'DISPONIBLE',
        (SELECT id_categorie FROM categorie WHERE libelle_categorie = 'Broyeur'),
        (SELECT id_personne FROM personne WHERE email_personne = 'luc.mazaud@earl-mazaud.fr'));

INSERT INTO automoteur (num_inventaire, puissance_ch, compteur_horaire, immatriculation)
VALUES ('MOI-01', 300, 2323.0, 'AA-123-BB'),
       ('TRA-01', 145, 1840.0, 'CC-456-DD');

INSERT INTO outil_attele (num_inventaire, largeur_travail_m, puissance_min_ch)
VALUES ('CHA-01', 1.60, 110),
       ('BRO-01', 2.50, 90);

-- Réservation confirmée R-0387 (B, C)
INSERT INTO reservation (num_reservation, date_demande, debut_reservation, fin_reservation, statut_reservation, num_inventaire, id_personne)
VALUES ('R-0387', '2026-08-01 09:00:00', '2026-08-13 07:00:00', '2026-08-14 20:00:00', 'CONFIRMEE', 'MOI-01',
        (SELECT id_personne FROM personne WHERE email_personne = 'jean.peyrat@gaec-trois-chenes.fr'));

-- Facture d'août 2026 du GAEC des Trois Chênes (E : 3 104,50 € HT, 3 725,40 € TTC, payée le 28/09/2026)
INSERT INTO facture (num_facture, date_emission, mois_facture, taux_tva, date_paiement, siret)
VALUES ('2026-0214', '2026-09-05', '2026-08', 20.00, '2026-09-28', '81234567800019');

-- Bons de travail : 0398 et 0412 facturés sur 2026-0214, plus 0431 en attente de facturation (C, E)
INSERT INTO bon_travail (num_bon, date_bon, quantite_realisee, commune_travail, observations, compteur_depart, compteur_retour, heures_chauffeur, num_inventaire, id_personne, num_reservation, matricule_chauffeur, num_facture)
VALUES ('0412', '2026-08-14', 18.50, 'Coussac-Bonneval', 'Bruit au batteur en fin de journée, courroie abîmée', 2314.5, 2323.0, 8.50, 'MOI-01',
        (SELECT id_personne FROM personne WHERE email_personne = 'jean.peyrat@gaec-trois-chenes.fr'), 'R-0387', 'S02', '2026-0214'),
       ('0398', '2026-08-03', 3.00, 'Coussac-Bonneval', 'Broyage bordure parcelle nord', NULL, NULL, NULL, 'BRO-01',
        (SELECT id_personne FROM personne WHERE email_personne = 'jean.peyrat@gaec-trois-chenes.fr'), NULL, NULL, '2026-0214'),
       ('0431', '2026-09-01', 4.00, 'Coussac-Bonneval', 'Broyage jachère septembre', NULL, NULL, NULL, 'BRO-01',
        (SELECT id_personne FROM personne WHERE email_personne = 'jean.peyrat@gaec-trois-chenes.fr'), NULL, NULL, NULL);

-- Pièces en stock et fiche d'atelier A-2026-087 sur casse du bon 0412 (D)
INSERT INTO piece (ref_fournisseur, libelle_piece, prix_unitaire_piece, quantite_stock)
VALUES ('84455012', 'Courroie d''entraînement du batteur', 186.40, 4),
       ('GR-400', 'Cartouche de graisse 400 g', 9.80, 24);

INSERT INTO intervention (num_fiche_atelier, date_intervention, type_intervention, duree_intervention_h, description_intervention, montant_franchise, num_inventaire, matricule, num_bon)
VALUES ('A-2026-087', '2026-08-16', 'REPARATION_CASSE', 3.50,
        'Remplacement de la courroie d''entraînement du batteur et graissage complet', 150.00, 'MOI-01', 'S03', '0412');

INSERT INTO utilisation_piece (num_fiche_atelier, ref_fournisseur, quantite_utilisee, prix_unitaire_applique)
VALUES ('A-2026-087', '84455012', 1, 186.40),
       ('A-2026-087', 'GR-400', 2, 9.80);

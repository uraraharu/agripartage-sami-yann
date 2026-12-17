package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.intervention.Intervention;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.OutilAttele;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FactureTest {

    private static final String NUM_FACTURE = "2026-0214";
    private static final YearMonth AOUT_2026 = YearMonth.of(2026, 8);
    private static final LocalDate EMISSION = LocalDate.of(2026, 9, 5);

    private Exploitation gaec;
    private Personne jean;
    private Personne luc;
    private Materiel moissonneuse;
    private Materiel broyeur;
    private Salarie chauffeur;
    private Salarie mecanicien;
    private BonTravail bon0412;
    private BonTravail bon0398;

    @BeforeEach
    void setUp() {
        gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Exploitation earl = new Exploitation("12345678900011", "EARL Mazaud",
                FormeJuridique.EARL, LocalDate.of(2021, 5, 10), 2);
        jean = new Personne("Peyrat", "Jean", gaec);
        luc = new Personne("Mazaud", "Luc", earl);

        Categorie categorieMoissonneuse = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        categorieMoissonneuse.ajouterTarif(2026, new BigDecimal("138.00"));
        moissonneuse = new Automoteur("MOI-01", "Moissonneuse", categorieMoissonneuse, luc,
                300, new BigDecimal("2314.5"));
        Categorie categorieBroyeur = new Categorie("Broyeur", UniteFacturation.HEURE);
        categorieBroyeur.ajouterTarif(2026, new BigDecimal("46.00"));
        broyeur = new OutilAttele("BRO-01", "Broyeur", categorieBroyeur, luc, new BigDecimal("2.50"), 90);

        chauffeur = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        chauffeur.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        mecanicien = new Salarie("S03", "Lacour", "Marc", Poste.MECANICIEN_ATELIER);
        mecanicien.ajouterTauxHoraire(2026, new BigDecimal("35.00"));

        bon0412 = new BonTravail("0412", moissonneuse, jean, LocalDate.of(2026, 8, 14), new BigDecimal("18.5"),
                new BigDecimal("2314.5"), new BigDecimal("2323.0"));
        bon0412.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
        bon0398 = new BonTravail("0398", broyeur, jean, LocalDate.of(2026, 8, 3), new BigDecimal("3"), null, null);
    }

    private Facture factureAout() {
        return new Facture(NUM_FACTURE, gaec, AOUT_2026, EMISSION);
    }

    private Intervention casse(BonTravail bon, String franchise) {
        return new Intervention("A-2026-087", bon.getMateriel(), mecanicien, LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, new BigDecimal(franchise));
    }

    @Nested
    @DisplayName("Création (RG45, RG48, RG51)")
    class Creation {

        @Test
        @DisplayName("une facture valide est émise, sans bon, au taux de TVA de 20 %")
        void creation_donneesValides() {
            Facture facture = factureAout();

            assertThat(facture.getNumFacture()).isEqualTo(NUM_FACTURE);
            assertThat(facture.getExploitation()).isSameAs(gaec);
            assertThat(facture.getMoisFacture()).isEqualTo(AOUT_2026);
            assertThat(facture.getDateEmission()).isEqualTo(EMISSION);
            assertThat(facture.getTauxTva()).isEqualByComparingTo("20.00");
            assertThat(facture.getBons()).isEmpty();
            assertThat(facture.estPayee()).isFalse();
            assertThat(facture.getDatePaiement()).isNull();
            assertThat(facture.totalTTC()).isEqualByComparingTo("0.00");
        }

        @ParameterizedTest(name = "numéro refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"2026-214", "2026-02140", "26-0214", "2026/0214", "2026-02A4", " 2026-0214"})
        @DisplayName("un numéro hors format AAAA-NNNN est refusé")
        void creation_numeroHorsFormat_leveException(String numero) {
            assertThatThrownBy(() -> new Facture(numero, gaec, AOUT_2026, EMISSION))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageStartingWith("Le numéro de facture doit respecter le format AAAA-NNNN");
        }

        @Test
        @DisplayName("la numérotation commence à 0001 et l'année du numéro est celle de l'émission (RG48)")
        void creation_numeroAnnuelInvalide_leveException() {
            assertThatThrownBy(() -> new Facture("2026-0000", gaec, AOUT_2026, EMISSION))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La numérotation des factures commence à 0001 chaque année (RG48) : 2026-0000");
            assertThatThrownBy(() -> new Facture("2025-0214", gaec, AOUT_2026, EMISSION))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'année du numéro de facture 2025-0214 doit être celle de l'émission (2026) (RG48)");
        }

        @Test
        @DisplayName("la facture de décembre émise en janvier porte un numéro de la nouvelle année")
        void creation_factureDecembreEmiseEnJanvier() {
            Facture facture = new Facture("2027-0001", gaec, YearMonth.of(2026, 12), LocalDate.of(2027, 1, 5));

            assertThat(facture.getNumFacture()).isEqualTo("2027-0001");
        }

        @Test
        @DisplayName("exploitation, mois et date d'émission sont obligatoires")
        void creation_donneeObligatoireManquante_leveException() {
            assertThatThrownBy(() -> new Facture(NUM_FACTURE, null, AOUT_2026, EMISSION))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'exploitation facturée est obligatoire (RG45)");
            assertThatThrownBy(() -> new Facture(NUM_FACTURE, gaec, null, EMISSION))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le mois facturé est obligatoire (RG45)");
            assertThatThrownBy(() -> new Facture(NUM_FACTURE, gaec, AOUT_2026, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date d'émission est obligatoire");
        }

        @Test
        @DisplayName("la facture d'un mois n'est émise qu'une fois le mois terminé")
        void creation_emissionAvantFinDuMois_leveException() {
            assertThatThrownBy(() -> new Facture(NUM_FACTURE, gaec, AOUT_2026, LocalDate.of(2026, 8, 31)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La facture du mois 2026-08 ne peut être émise qu'après la fin du mois,"
                            + " à partir du 2026-09-01");

            Facture premierJour = new Facture(NUM_FACTURE, gaec, AOUT_2026, LocalDate.of(2026, 9, 1));
            assertThat(premierJour.getDateEmission()).isEqualTo(LocalDate.of(2026, 9, 1));
        }
    }

    @Nested
    @DisplayName("Ajout des bons (RG45, RG46)")
    class AjoutBons {

        @Test
        @DisplayName("un bon du mois et de l'exploitation est ajouté, des deux côtés")
        void ajouterBon_valide_associationBidirectionnelle() {
            Facture facture = factureAout();

            facture.ajouterBon(bon0412);

            assertThat(facture.getBons()).containsExactly(bon0412);
            assertThat(bon0412.getFacture()).isSameAs(facture);
            assertThat(bon0412.estFacture()).isTrue();
            assertThatThrownBy(() -> facture.getBons().clear()).isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("un bon déjà facturé est refusé (RG46)")
        void ajouterBon_dejaFacture_leveException() {
            factureAout().ajouterBon(bon0412);
            Facture autre = new Facture("2026-0215", gaec, AOUT_2026, EMISSION);

            assertThatThrownBy(() -> autre.ajouterBon(bon0412))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le bon 0412 est déjà facturé (facture 2026-0214) : un bon n'est facturé"
                            + " qu'une seule fois (RG46)");
            assertThat(autre.getBons()).isEmpty();
        }

        @Test
        @DisplayName("un bon d'une autre exploitation est refusé (RG45)")
        void ajouterBon_autreExploitation_leveException() {
            BonTravail bonEarl = new BonTravail("0420", broyeur, luc, LocalDate.of(2026, 8, 20),
                    BigDecimal.ONE, null, null);

            assertThatThrownBy(() -> factureAout().ajouterBon(bonEarl))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon 0420 appartient à une autre exploitation que celle de la facture (RG45)");
            assertThat(bonEarl.estFacture()).isFalse();
        }

        @Test
        @DisplayName("un bon d'un autre mois est refusé, y compris le 1er du mois suivant (RG45)")
        void ajouterBon_autreMois_leveException() {
            BonTravail bonSeptembre = new BonTravail("0430", broyeur, jean, LocalDate.of(2026, 9, 1),
                    BigDecimal.ONE, null, null);

            assertThatThrownBy(() -> factureAout().ajouterBon(bonSeptembre))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon 0430 du 2026-09-01 n'est pas du mois facturé 2026-08 (RG45)");
        }

        @Test
        @DisplayName("un bon dont le montant ne peut pas être calculé est refusé")
        void ajouterBon_montantIncalculable_leveException() {
            Facture facture2025 = new Facture("2025-0100", gaec, YearMonth.of(2025, 8), LocalDate.of(2025, 9, 5));
            BonTravail bon2025 = new BonTravail("0101", broyeur, jean, LocalDate.of(2025, 8, 10),
                    BigDecimal.ONE, null, null);

            assertThatThrownBy(() -> facture2025.ajouterBon(bon2025))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le montant du bon 0101 ne peut pas être calculé : tarif de la catégorie"
                            + " ou taux du chauffeur manquant pour 2025");
        }

        @Test
        @DisplayName("un bon absent est refusé ; une facture payée ne reçoit plus de bon")
        void ajouterBon_absentOuFacturePayee_leveException() {
            Facture facture = factureAout();
            assertThatThrownBy(() -> facture.ajouterBon(null)).isInstanceOf(IllegalArgumentException.class);

            facture.enregistrerPaiement(LocalDate.of(2026, 9, 28));
            assertThatThrownBy(() -> facture.ajouterBon(bon0398))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La facture 2026-0214 est payée : elle ne peut plus être modifiée");
        }

        @Test
        @DisplayName("un bon ne se rattache à une facture que par Facture.ajouterBon")
        void affecterFacture_horsAjouterBon_leveException() {
            Facture facture = factureAout();

            assertThatThrownBy(() -> bon0412.affecterFacture(facture))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon 0412 doit être ajouté par Facture.ajouterBon");
            assertThatThrownBy(() -> bon0412.affecterFacture(null)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("libérer les bons d'une facture non payée les rend de nouveau facturables")
        void libererBons_facturesNonPayee_bonsLiberes() {
            Facture facture = factureAout();
            facture.ajouterBon(bon0412);
            facture.ajouterBon(bon0398);

            facture.libererBons();

            assertThat(facture.getBons()).isEmpty();
            assertThat(bon0412.estFacture()).isFalse();
            assertThat(bon0398.getFacture()).isNull();
            new Facture("2026-0215", gaec, AOUT_2026, EMISSION).ajouterBon(bon0412);
            assertThat(bon0412.getFacture().getNumFacture()).isEqualTo("2026-0215");
        }

        @Test
        @DisplayName("les bons d'une facture payée ne peuvent pas être libérés")
        void libererBons_facturePayee_leveException() {
            Facture facture = factureAout();
            facture.ajouterBon(bon0412);
            facture.enregistrerPaiement(LocalDate.of(2026, 9, 28));

            assertThatThrownBy(facture::libererBons).isInstanceOf(IllegalStateException.class);
            assertThat(bon0412.getFacture()).isSameAs(facture);
        }
    }

    @Nested
    @DisplayName("Bon facturé figé (RG46, RG47)")
    class BonFacture {

        @Test
        @DisplayName("un bon facturé ne peut plus changer de montant ni de réservation")
        void bonFacture_modificationsRefusees() {
            factureAout().ajouterBon(bon0412);

            assertThatThrownBy(() -> bon0412.modifierRealisation(LocalDate.of(2026, 8, 14), BigDecimal.TEN,
                    new BigDecimal("2314.5"), new BigDecimal("2323.0")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le bon 0412 est facturé (facture 2026-0214) : il ne peut plus être modifié"
                            + " ni supprimé (RG46)");
            assertThatThrownBy(bon0412::retirerChauffeur).isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> bon0412.affecterChauffeur(chauffeur, BigDecimal.ONE))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(bon0412::detacherReservation).isInstanceOf(IllegalStateException.class);
            assertThat(bon0412.getQuantiteRealisee()).isEqualByComparingTo("18.50");
            assertThat(bon0412.getHeuresChauffeur()).isEqualByComparingTo("8.50");

            bon0412.setObservations("Courroie abîmée");
            assertThat(bon0412.getObservations()).isEqualTo("Courroie abîmée");
        }

        @Test
        @DisplayName("une casse ne peut plus être déclarée sur un bon déjà facturé (RG47)")
        void casse_surBonFacture_leveException() {
            factureAout().ajouterBon(bon0412);

            assertThatThrownBy(() -> casse(bon0412, "150.00"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("est déjà facturé : la franchise de casse ne peut plus être ajoutée");
            assertThat(bon0412.getInterventions()).isEmpty();
        }

        @Test
        @DisplayName("la franchise d'un bon facturé est figée, la description reste modifiable")
        void interventionSurBonFacture_franchiseFigee() {
            Intervention intervention = casse(bon0412, "150.00");
            factureAout().ajouterBon(bon0412);

            assertThatThrownBy(() -> intervention.modifier(mecanicien, intervention.getDateIntervention(),
                    TypeIntervention.REPARATION_CASSE, intervention.getDureeHeures(), null, bon0412,
                    new BigDecimal("200.00")))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(intervention::detacherDuBon).isInstanceOf(IllegalStateException.class);
            assertThat(intervention.getMontantFranchise()).isEqualByComparingTo("150.00");
            assertThat(bon0412.getInterventions()).containsExactly(intervention);

            intervention.modifier(mecanicien, intervention.getDateIntervention(), TypeIntervention.REPARATION_CASSE,
                    intervention.getDureeHeures(), "Remplacement de la courroie", bon0412, new BigDecimal("150"));
            assertThat(intervention.getDescription()).isEqualTo("Remplacement de la courroie");
        }
    }

    @Nested
    @DisplayName("Franchises et totaux (RG41, RG47, RG51)")
    class Totaux {

        @Test
        @DisplayName("exemple de la facture 2026-0214 : HT 3 104,50 €, TVA 620,90 €, TTC 3 725,40 €")
        void totaux_exempleDocumentE() {
            casse(bon0412, "150.00");
            Facture facture = factureAout();
            facture.ajouterBon(bon0398);
            facture.ajouterBon(bon0412);

            assertThat(facture.totalBonsHT()).isEqualByComparingTo("2954.50");
            assertThat(facture.totalFranchises()).isEqualByComparingTo("150.00");
            assertThat(facture.totalHT()).isEqualByComparingTo("3104.50");
            assertThat(facture.montantTva()).isEqualByComparingTo("620.90");
            assertThat(facture.totalTTC()).isEqualByComparingTo("3725.40");
            assertThat(facture.totalTTC().scale()).isEqualTo(2);
        }

        @Test
        @DisplayName("les interventions sont rattachées au bon des deux côtés ; seules les casses ont une franchise")
        void interventions_associationBidirectionnelleEtFranchises() {
            Intervention intervention = casse(bon0412, "150.00");

            assertThat(bon0412.getInterventions()).containsExactly(intervention);
            assertThat(bon0412.montantFranchises()).isEqualByComparingTo("150.00");
            assertThat(bon0398.montantFranchises()).isEqualByComparingTo("0.00");

            intervention.detacherDuBon();
            assertThat(bon0412.getInterventions()).isEmpty();
        }

        @Test
        @DisplayName("changer le bon d'une casse la déplace d'un bon à l'autre")
        void intervention_changementDeBon_deplacee() {
            BonTravail autreBon = new BonTravail("0413", moissonneuse, jean, LocalDate.of(2026, 8, 15),
                    BigDecimal.ONE, new BigDecimal("2323.0"), new BigDecimal("2330.0"));
            Intervention intervention = casse(bon0412, "150.00");

            intervention.modifier(mecanicien, intervention.getDateIntervention(), TypeIntervention.REPARATION_CASSE,
                    intervention.getDureeHeures(), null, autreBon, new BigDecimal("150.00"));

            assertThat(bon0412.getInterventions()).isEmpty();
            assertThat(autreBon.getInterventions()).containsExactly(intervention);
        }

        @Test
        @DisplayName("la TVA est arrondie au centime")
        void montantTva_arrondiAuCentime() {
            BonTravail petitBon = new BonTravail("0399", broyeur, jean, LocalDate.of(2026, 8, 4),
                    new BigDecimal("0.03"), null, null);
            Facture facture = factureAout();
            facture.ajouterBon(petitBon);

            assertThat(facture.totalHT()).isEqualByComparingTo("1.38");
            assertThat(facture.montantTva()).isEqualByComparingTo("0.28");
            assertThat(facture.totalTTC()).isEqualByComparingTo("1.66");
        }
    }

    @Nested
    @DisplayName("Échéance, statut et paiement (RG49, RG50, RG52)")
    class Paiement {

        @Test
        @DisplayName("l'échéance est à 30 jours ; émise jusqu'à l'échéance incluse, en retard ensuite")
        void statut_selonEcheance() {
            Facture facture = factureAout();

            assertThat(facture.dateEcheance()).isEqualTo(LocalDate.of(2026, 10, 5));
            assertThat(facture.statutAu(EMISSION)).isEqualTo(StatutFacture.EMISE);
            assertThat(facture.statutAu(LocalDate.of(2026, 10, 5))).isEqualTo(StatutFacture.EMISE);
            assertThat(facture.statutAu(LocalDate.of(2026, 10, 6))).isEqualTo(StatutFacture.EN_RETARD);
            assertThatThrownBy(() -> facture.statutAu(null)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("une facture payée a une date de paiement et reste payée après l'échéance")
        void enregistrerPaiement_valide_facturePayee() {
            Facture facture = factureAout();

            facture.enregistrerPaiement(LocalDate.of(2026, 9, 28));

            assertThat(facture.estPayee()).isTrue();
            assertThat(facture.getDatePaiement()).isEqualTo(LocalDate.of(2026, 9, 28));
            assertThat(facture.statutAu(LocalDate.of(2027, 1, 1))).isEqualTo(StatutFacture.PAYEE);
        }

        @Test
        @DisplayName("un paiement le jour de l'émission ou en retard est accepté")
        void enregistrerPaiement_bornes_acceptees() {
            Facture jourMeme = factureAout();
            jourMeme.enregistrerPaiement(EMISSION);
            Facture enRetard = new Facture("2026-0215", gaec, AOUT_2026, EMISSION);
            enRetard.enregistrerPaiement(LocalDate.of(2026, 11, 2));

            assertThat(jourMeme.estPayee()).isTrue();
            assertThat(enRetard.statutAu(LocalDate.of(2026, 11, 2))).isEqualTo(StatutFacture.PAYEE);
        }

        @Test
        @DisplayName("un paiement absent, antérieur à l'émission ou en double est refusé")
        void enregistrerPaiement_invalide_leveException() {
            Facture facture = factureAout();

            assertThatThrownBy(() -> facture.enregistrerPaiement(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date de paiement est obligatoire (RG52)");
            assertThatThrownBy(() -> facture.enregistrerPaiement(LocalDate.of(2026, 9, 4)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date de paiement (2026-09-04) ne peut pas précéder la date d'émission (2026-09-05)");
            assertThat(facture.estPayee()).isFalse();

            facture.enregistrerPaiement(LocalDate.of(2026, 9, 28));
            assertThatThrownBy(() -> facture.enregistrerPaiement(LocalDate.of(2026, 9, 30)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(facture.getDatePaiement()).isEqualTo(LocalDate.of(2026, 9, 28));
        }

        @Test
        @DisplayName("libellés des statuts")
        void libelles() {
            assertThat(StatutFacture.EMISE.getLibelle()).isEqualTo("émise");
            assertThat(StatutFacture.PAYEE.getLibelle()).isEqualTo("payée");
            assertThat(StatutFacture.EN_RETARD.getLibelle()).isEqualTo("en retard");
        }
    }

    @Nested
    @DisplayName("Numérotation annuelle (RG48)")
    class Numerotation {

        @Test
        @DisplayName("la première facture de l'année porte le numéro 0001")
        void numeroSuivant_premiereDeLAnnee() {
            assertThat(Facture.numeroSuivant(2026, null)).isEqualTo("2026-0001");
            assertThat(Facture.numeroSuivant(2027, null)).isEqualTo("2027-0001");
        }

        @Test
        @DisplayName("le numéro suivant est le dernier numéro de l'année plus un, sur quatre chiffres")
        void numeroSuivant_dernierPlusUn() {
            assertThat(Facture.numeroSuivant(2026, "2026-0213")).isEqualTo("2026-0214");
            assertThat(Facture.numeroSuivant(2026, "2026-0009")).isEqualTo("2026-0010");
            assertThat(Facture.numeroSuivant(2026, "2026-9998")).isEqualTo("2026-9999");
        }

        @Test
        @DisplayName("un dernier numéro mal formé ou d'une autre année est refusé")
        void numeroSuivant_dernierNumeroInvalide_leveException() {
            assertThatThrownBy(() -> Facture.numeroSuivant(2026, "2025-0150"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le dernier numéro 2025-0150 n'est pas un numéro de facture de 2026");
            assertThatThrownBy(() -> Facture.numeroSuivant(2026, "2026-15"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("au-delà de 9999 factures dans l'année, la numérotation est épuisée")
        void numeroSuivant_epuise_leveException() {
            assertThatThrownBy(() -> Facture.numeroSuivant(2026, "2026-9999"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Les numéros de facture de 2026 sont épuisés (2026-9999)");
        }
    }

    @Nested
    @DisplayName("Identité et conversion du mois")
    class Identite {

        @Test
        @DisplayName("égalité sur le numéro ; toString sans les bons")
        void equalsHashCodeToString() {
            Facture facture = factureAout();
            Facture memeNumero = new Facture(NUM_FACTURE, gaec, YearMonth.of(2026, 7), EMISSION);

            assertThat(facture).isEqualTo(memeNumero).hasSameHashCodeAs(memeNumero)
                    .isNotEqualTo(new Facture("2026-0215", gaec, AOUT_2026, EMISSION));
            assertThat(facture.toString())
                    .isEqualTo("Facture{numFacture='2026-0214', moisFacture=2026-08, dateEmission=2026-09-05}");
        }

        @Test
        @DisplayName("le mois est stocké au format AAAA-MM")
        void convertisseurMois() {
            ConvertisseurMois convertisseur = new ConvertisseurMois();

            assertThat(convertisseur.convertToDatabaseColumn(AOUT_2026)).isEqualTo("2026-08");
            assertThat(convertisseur.convertToEntityAttribute("2026-08")).isEqualTo(AOUT_2026);
            assertThat(convertisseur.convertToDatabaseColumn(null)).isNull();
            assertThat(convertisseur.convertToEntityAttribute(null)).isNull();
        }
    }
}

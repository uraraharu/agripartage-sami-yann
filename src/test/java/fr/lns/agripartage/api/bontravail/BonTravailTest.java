package fr.lns.agripartage.api.bontravail;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.OutilAttele;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.Reservation;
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
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BonTravailTest {

    private static final String NUM_BON = "0412";
    private static final LocalDate DATE_BON = LocalDate.of(2026, 8, 14);
    private static final BigDecimal QUANTITE = new BigDecimal("18.5");
    private static final BigDecimal DEPART = new BigDecimal("2314.5");
    private static final BigDecimal RETOUR = new BigDecimal("2323.0");

    private Exploitation gaec;
    private Personne responsable;
    private Personne redacteur;
    private Personne autreExploitant;
    private Categorie categorieMoissonneuse;
    private Materiel moissonneuse;
    private Materiel charrue;
    private Salarie chauffeur;
    private Salarie mecanicien;

    @BeforeEach
    void setUp() {
        gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Exploitation earl = new Exploitation("12345678900011", "EARL Mazaud",
                FormeJuridique.EARL, LocalDate.of(2021, 5, 10), 2);
        responsable = new Personne("Faure", "Paul", earl);
        redacteur = new Personne("Peyrat", "Jean", gaec);
        autreExploitant = new Personne("Mazaud", "Luc", earl);

        categorieMoissonneuse = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        categorieMoissonneuse.ajouterTarif(2026, new BigDecimal("138.00"));
        categorieMoissonneuse.ajouterTarif(2027, new BigDecimal("150.00"));
        moissonneuse = new Automoteur("MOI-01", "Moissonneuse", categorieMoissonneuse, responsable,
                300, new BigDecimal("2314.5"));

        Categorie categorieCharrue = new Categorie("Charrue", UniteFacturation.HECTARE);
        categorieCharrue.ajouterTarif(2026, new BigDecimal("25.55"));
        charrue = new OutilAttele("CHA-01", "Charrue", categorieCharrue, responsable, new BigDecimal("1.60"), 110);

        chauffeur = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        chauffeur.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        mecanicien = new Salarie("S03", "Lacour", "Marc", Poste.MECANICIEN_ATELIER);
    }

    private BonTravail bonMoissonneuse() {
        return new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE, DEPART, RETOUR);
    }

    private BonTravail bonCharrue() {
        return new BonTravail("0413", charrue, redacteur, DATE_BON, new BigDecimal("4"), null, null);
    }

    private Reservation reservationConfirmee(String numero, Materiel materiel, Personne demandeur) {
        Reservation reservation = new Reservation(numero, materiel, demandeur,
                LocalDateTime.of(2026, 8, 10, 9, 0),
                LocalDateTime.of(2026, 8, 13, 7, 0),
                LocalDateTime.of(2026, 8, 14, 20, 0));
        reservation.confirmer(responsable);
        return reservation;
    }

    @Nested
    @DisplayName("Création (RG13, RG28 à RG30)")
    class Creation {

        @Test
        @DisplayName("un bon d'automoteur valide est créé sans réservation ni chauffeur")
        void creation_automoteurValide_donneesEnregistrees() {
            BonTravail bon = bonMoissonneuse();

            assertThat(bon.getNumBon()).isEqualTo(NUM_BON);
            assertThat(bon.getMateriel()).isSameAs(moissonneuse);
            assertThat(bon.getRedacteur()).isSameAs(redacteur);
            assertThat(bon.getExploitation()).isSameAs(gaec);
            assertThat(bon.getDateBon()).isEqualTo(DATE_BON);
            assertThat(bon.getQuantiteRealisee()).isEqualByComparingTo("18.50");
            assertThat(bon.getQuantiteRealisee().scale()).isEqualTo(2);
            assertThat(bon.getCompteurDepart()).isEqualByComparingTo("2314.5");
            assertThat(bon.getCompteurRetour()).isEqualByComparingTo("2323.0");
            assertThat(bon.heuresMoteur()).isEqualByComparingTo("8.5");
            assertThat(bon.getReservation()).isNull();
            assertThat(bon.getChauffeur()).isNull();
            assertThat(bon.getHeuresChauffeur()).isNull();
        }

        @Test
        @DisplayName("un bon d'outil attelé se crée sans compteurs ; ses heures moteur sont absentes")
        void creation_outilAtteleSansCompteurs_accepte() {
            BonTravail bon = bonCharrue();

            assertThat(bon.getCompteurDepart()).isNull();
            assertThat(bon.getCompteurRetour()).isNull();
            assertThat(bon.heuresMoteur()).isNull();
        }

        @ParameterizedTest(name = "numéro refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"412", "04120", "04A2", " 0412", "B-0412"})
        @DisplayName("un numéro qui n'a pas exactement 4 chiffres est refusé")
        void creation_numeroInvalide_leveException(String numero) {
            assertThatThrownBy(() -> new BonTravail(numero, moissonneuse, redacteur, DATE_BON, QUANTITE, DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageStartingWith("Le numéro de bon doit comporter exactement 4 chiffres");
        }

        @Test
        @DisplayName("le matériel est obligatoire (RG28)")
        void creation_sansMateriel_leveException() {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, null, redacteur, DATE_BON, QUANTITE, DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le matériel du bon de travail est obligatoire (RG28)");
        }

        @Test
        @DisplayName("un matériel réformé ne peut plus être utilisé (RG13)")
        void creation_materielReforme_leveException() {
            moissonneuse.setEtat(EtatMateriel.REFORME);

            assertThatThrownBy(this::creerBonValide)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("réformé");
        }

        private void creerBonValide() {
            bonMoissonneuse();
        }

        @Test
        @DisplayName("la personne qui remplit le bon est obligatoire et adhérente (RG28)")
        void creation_redacteurAbsentOuSansExploitation_leveException() {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, null, DATE_BON, QUANTITE, DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La personne qui remplit le bon est obligatoire (RG28)");

            gaec.retirerMembre(redacteur);
            assertThatThrownBy(this::creerBonValide)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La personne qui remplit le bon doit être rattachée à une exploitation (RG28)");
        }

        @Test
        @DisplayName("la date du bon est obligatoire (RG28)")
        void creation_sansDate_leveException() {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, null, QUANTITE, DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date du bon est obligatoire (RG28)");
        }

        @ParameterizedTest(name = "quantité refusée : {0}")
        @ValueSource(strings = {"0", "0.00", "-1", "-0.01"})
        @DisplayName("une quantité nulle ou négative est refusée (RG29)")
        void creation_quantiteNonPositive_leveException(String quantite) {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON,
                    new BigDecimal(quantite), DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité réalisée doit être strictement positive (RG29)");
        }

        @Test
        @DisplayName("la quantité est obligatoire, au centième près et bornée")
        void creation_quantiteAbsenteOuMalFormee_leveException() {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, null, DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité réalisée est obligatoire (RG29)");
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON,
                    new BigDecimal("1.234"), DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité réalisée ne doit pas comporter plus de 2 décimale(s)");
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON,
                    new BigDecimal("1000000"), DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité réalisée ne doit pas dépasser 999999.99");
        }

        @Test
        @DisplayName("la plus petite quantité positive (0,01) est acceptée")
        void creation_quantiteMinimale_acceptee() {
            BonTravail bon = new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON,
                    new BigDecimal("0.01"), DEPART, RETOUR);

            assertThat(bon.getQuantiteRealisee()).isEqualByComparingTo("0.01");
        }
    }

    @Nested
    @DisplayName("Compteurs d'un automoteur (RG30)")
    class Compteurs {

        @Test
        @DisplayName("des compteurs de départ et de retour égaux sont acceptés (0 heure moteur)")
        void creation_compteursEgaux_accepte() {
            BonTravail bon = new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE, DEPART, DEPART);

            assertThat(bon.heuresMoteur()).isEqualByComparingTo("0");
        }

        @Test
        @DisplayName("un compteur de retour inférieur au départ est refusé")
        void creation_retourInferieurDepart_leveException() {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE,
                    RETOUR, DEPART))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur de retour doit être supérieur ou égal au compteur de départ (RG30)");
        }

        @Test
        @DisplayName("les deux compteurs sont obligatoires pour un automoteur")
        void creation_automoteurSansCompteur_leveException() {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE, null, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les compteurs de départ et de retour sont obligatoires pour un automoteur (RG30)");
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE, DEPART, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les compteurs de départ et de retour sont obligatoires pour un automoteur (RG30)");
        }

        @Test
        @DisplayName("un outil attelé n'a pas de compteurs")
        void creation_outilAtteleAvecCompteurs_leveException() {
            assertThatThrownBy(() -> new BonTravail("0413", charrue, redacteur, DATE_BON, QUANTITE, DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les compteurs horaires ne concernent que les automoteurs (RG30)");
        }

        @Test
        @DisplayName("un compteur négatif ou à deux décimales est refusé")
        void creation_compteurMalForme_leveException() {
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE,
                    new BigDecimal("-1"), RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur de départ ne peut pas être négatif");
            assertThatThrownBy(() -> new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE,
                    DEPART, new BigDecimal("2323.05")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur de retour ne doit pas comporter plus de 1 décimale(s)");
        }
    }

    @Nested
    @DisplayName("Correction de la réalisation")
    class ModifierRealisation {

        @Test
        @DisplayName("date, quantité et compteurs sont corrigés ensemble")
        void modifierRealisation_valeursValides_appliquees() {
            BonTravail bon = bonMoissonneuse();

            bon.modifierRealisation(LocalDate.of(2026, 8, 15), new BigDecimal("20"),
                    new BigDecimal("2323.0"), new BigDecimal("2330.0"));

            assertThat(bon.getDateBon()).isEqualTo(LocalDate.of(2026, 8, 15));
            assertThat(bon.getQuantiteRealisee()).isEqualByComparingTo("20.00");
            assertThat(bon.heuresMoteur()).isEqualByComparingTo("7.0");
        }

        @Test
        @DisplayName("une correction refusée laisse le bon inchangé")
        void modifierRealisation_refusee_bonInchange() {
            BonTravail bon = bonMoissonneuse();

            assertThatThrownBy(() -> bon.modifierRealisation(LocalDate.of(2026, 8, 15), new BigDecimal("20"),
                    RETOUR, DEPART))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> bon.modifierRealisation(LocalDate.of(2026, 8, 15), BigDecimal.ZERO,
                    DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class);

            assertThat(bon.getDateBon()).isEqualTo(DATE_BON);
            assertThat(bon.getQuantiteRealisee()).isEqualByComparingTo("18.50");
            assertThat(bon.getCompteurDepart()).isEqualByComparingTo(DEPART);
            assertThat(bon.getCompteurRetour()).isEqualByComparingTo(RETOUR);
        }

        @Test
        @DisplayName("des compteurs donnant moins d'heures moteur que le chauffeur sont refusés (RG35)")
        void modifierRealisation_heuresMoteurSousHeuresChauffeur_leveException() {
            BonTravail bon = bonMoissonneuse();
            bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));

            assertThatThrownBy(() -> bon.modifierRealisation(DATE_BON, QUANTITE, DEPART, new BigDecimal("2320.0")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("(RG35)");
            assertThat(bon.getCompteurRetour()).isEqualByComparingTo(RETOUR);
        }

        @Test
        @DisplayName("une nouvelle date hors de la réservation rattachée est refusée (RG32)")
        void modifierRealisation_dateHorsReservation_leveException() {
            BonTravail bon = bonMoissonneuse();
            bon.rattacherReservation(reservationConfirmee("R-0387", moissonneuse, redacteur));

            assertThatThrownBy(() -> bon.modifierRealisation(LocalDate.of(2026, 8, 16), QUANTITE, DEPART, RETOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("(RG32)");
            assertThat(bon.getDateBon()).isEqualTo(DATE_BON);
        }

        @Test
        @DisplayName("commune et observations sont facultatives, nettoyées et bornées")
        void textesFacultatifs() {
            BonTravail bon = bonMoissonneuse();

            bon.setCommuneTravail("  Coussac-Bonneval ");
            bon.setObservations("Bruit au batteur en fin de journée, courroie abîmée");
            assertThat(bon.getCommuneTravail()).isEqualTo("Coussac-Bonneval");
            assertThat(bon.getObservations()).startsWith("Bruit au batteur");

            bon.setCommuneTravail("  ");
            bon.setObservations(null);
            assertThat(bon.getCommuneTravail()).isNull();
            assertThat(bon.getObservations()).isNull();

            assertThatThrownBy(() -> bon.setCommuneTravail("x".repeat(61)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La commune ne doit pas dépasser 60 caractères");
            assertThatThrownBy(() -> bon.setObservations("x".repeat(501)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les observations ne doivent pas dépasser 500 caractères");
        }
    }

    @Nested
    @DisplayName("Réservation (RG26, RG31, RG32)")
    class RattachementReservation {

        @Test
        @DisplayName("un bon se rattache à une réservation confirmée, des deux côtés")
        void rattacher_reservationConfirmee_associationBidirectionnelle() {
            BonTravail bon = bonMoissonneuse();
            Reservation reservation = reservationConfirmee("R-0387", moissonneuse, redacteur);

            bon.rattacherReservation(reservation);

            assertThat(bon.getReservation()).isSameAs(reservation);
            assertThat(reservation.getBons()).containsExactly(bon);
        }

        @Test
        @DisplayName("une réservation peut donner plusieurs bons (RG31)")
        void rattacher_deuxBons_memeReservation() {
            Reservation reservation = reservationConfirmee("R-0387", moissonneuse, redacteur);
            BonTravail premier = bonMoissonneuse();
            BonTravail second = new BonTravail("0414", moissonneuse, redacteur, LocalDate.of(2026, 8, 13),
                    QUANTITE, new BigDecimal("2300.0"), new BigDecimal("2310.0"));

            premier.rattacherReservation(reservation);
            second.rattacherReservation(reservation);

            assertThat(reservation.getBons()).containsExactly(premier, second);
        }

        @Test
        @DisplayName("le jour de début et le jour de fin de la réservation sont acceptés")
        void rattacher_dateAuxBornes_acceptee() {
            Reservation reservation = reservationConfirmee("R-0387", moissonneuse, redacteur);
            BonTravail auDebut = new BonTravail("0414", moissonneuse, redacteur, LocalDate.of(2026, 8, 13),
                    QUANTITE, DEPART, RETOUR);

            auDebut.rattacherReservation(reservation);
            bonMoissonneuse().rattacherReservation(reservation);

            assertThat(reservation.getBons()).hasSize(2);
        }

        @Test
        @DisplayName("changer de réservation retire le bon de l'ancienne ; détacher le retire des deux côtés")
        void rattacherPuisDetacher_ancienneReservationMiseAJour() {
            Reservation matin = new Reservation("R-0387", moissonneuse, redacteur,
                    LocalDateTime.of(2026, 8, 10, 9, 0),
                    LocalDateTime.of(2026, 8, 14, 6, 0),
                    LocalDateTime.of(2026, 8, 14, 12, 0));
            Reservation apresMidi = new Reservation("R-0390", moissonneuse, redacteur,
                    LocalDateTime.of(2026, 8, 11, 9, 0),
                    LocalDateTime.of(2026, 8, 14, 12, 0),
                    LocalDateTime.of(2026, 8, 14, 20, 0));
            matin.confirmer(responsable);
            apresMidi.confirmer(responsable);
            BonTravail bon = bonMoissonneuse();

            bon.rattacherReservation(matin);
            bon.rattacherReservation(apresMidi);

            assertThat(bon.getReservation()).isSameAs(apresMidi);
            assertThat(matin.getBons()).isEmpty();
            assertThat(apresMidi.getBons()).containsExactly(bon);

            bon.detacherReservation();
            assertThat(bon.getReservation()).isNull();
            assertThat(apresMidi.getBons()).isEmpty();
            bon.detacherReservation();
            assertThat(bon.getReservation()).isNull();
        }

        @Test
        @DisplayName("une réservation annulée ne donne lieu à aucun bon (RG26)")
        void rattacher_reservationAnnulee_leveException() {
            Reservation reservation = new Reservation("R-0387", moissonneuse, redacteur,
                    LocalDateTime.of(2026, 8, 10, 9, 0),
                    LocalDateTime.of(2026, 8, 13, 7, 0),
                    LocalDateTime.of(2026, 8, 14, 20, 0));
            reservation.annuler();
            BonTravail bon = bonMoissonneuse();

            assertThatThrownBy(() -> bon.rattacherReservation(reservation))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La réservation R-0387 est annulée : elle ne peut donner lieu à aucun bon (RG26)");
            assertThat(bon.getReservation()).isNull();
            assertThat(reservation.getBons()).isEmpty();
        }

        @Test
        @DisplayName("une réservation seulement demandée ne donne pas encore de bon")
        void rattacher_reservationDemandee_leveException() {
            Reservation reservation = new Reservation("R-0387", moissonneuse, redacteur,
                    LocalDateTime.of(2026, 8, 10, 9, 0),
                    LocalDateTime.of(2026, 8, 13, 7, 0),
                    LocalDateTime.of(2026, 8, 14, 20, 0));

            assertThat(reservation.getStatut()).isEqualTo(EtatReservation.DEMANDEE);
            assertThatThrownBy(() -> bonMoissonneuse().rattacherReservation(reservation))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("n'est pas confirmée");
        }

        @Test
        @DisplayName("la réservation doit porter sur le même matériel (RG32)")
        void rattacher_autreMateriel_leveException() {
            Reservation reservation = reservationConfirmee("R-0387", charrue, redacteur);

            assertThatThrownBy(() -> bonMoissonneuse().rattacherReservation(reservation))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La réservation R-0387 porte sur un autre matériel que le bon (RG32)");
        }

        @Test
        @DisplayName("la date du bon doit être dans la période réservée (RG32)")
        void rattacher_dateHorsPeriode_leveException() {
            Reservation reservation = reservationConfirmee("R-0387", moissonneuse, redacteur);
            BonTravail bon = new BonTravail(NUM_BON, moissonneuse, redacteur, LocalDate.of(2026, 8, 15),
                    QUANTITE, DEPART, RETOUR);

            assertThatThrownBy(() -> bon.rattacherReservation(reservation))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date du bon (2026-08-15) doit être comprise dans la période"
                            + " de la réservation R-0387 (RG32)");
        }

        @Test
        @DisplayName("la réservation doit venir de l'exploitation du bon")
        void rattacher_autreExploitation_leveException() {
            Reservation reservation = reservationConfirmee("R-0387", moissonneuse, autreExploitant);

            assertThatThrownBy(() -> bonMoissonneuse().rattacherReservation(reservation))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La réservation R-0387 a été faite par une autre exploitation que celle du bon");
        }

        @Test
        @DisplayName("une réservation absente est refusée")
        void rattacher_null_leveException() {
            assertThatThrownBy(() -> bonMoissonneuse().rattacherReservation(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Chauffeur (RG33, RG35, RG37)")
    class Chauffeur {

        @Test
        @DisplayName("un chauffeur-mécanicien est affecté avec ses heures, puis retiré")
        void affecterPuisRetirer() {
            BonTravail bon = bonMoissonneuse();

            bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
            assertThat(bon.getChauffeur()).isSameAs(chauffeur);
            assertThat(bon.getHeuresChauffeur()).isEqualByComparingTo("8.50");

            bon.retirerChauffeur();
            assertThat(bon.getChauffeur()).isNull();
            assertThat(bon.getHeuresChauffeur()).isNull();
        }

        @Test
        @DisplayName("un mécanicien d'atelier ne peut pas être chauffeur (RG37)")
        void affecter_mecanicien_leveException() {
            BonTravail bon = bonMoissonneuse();

            assertThatThrownBy(() -> bon.affecterChauffeur(mecanicien, new BigDecimal("2")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le salarié S03 n'est pas chauffeur-mécanicien : il ne peut pas être chauffeur"
                            + " sur un bon (RG37)");
            assertThat(bon.getChauffeur()).isNull();
        }

        @Test
        @DisplayName("les heures chauffeur sont obligatoires et strictement positives (RG33)")
        void affecter_heuresInvalides_leveException() {
            BonTravail bon = bonMoissonneuse();

            assertThatThrownBy(() -> bon.affecterChauffeur(chauffeur, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les heures du chauffeur sont obligatoires (RG33)");
            assertThatThrownBy(() -> bon.affecterChauffeur(chauffeur, BigDecimal.ZERO))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les heures du chauffeur doivent être strictement positives (RG33)");
            assertThatThrownBy(() -> bon.affecterChauffeur(null, BigDecimal.ONE))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("les heures chauffeur ne dépassent pas les heures moteur ; l'égalité est acceptée (RG35)")
        void affecter_heuresSuperieuresHeuresMoteur_leveException() {
            BonTravail bon = bonMoissonneuse();

            assertThatThrownBy(() -> bon.affecterChauffeur(chauffeur, new BigDecimal("8.51")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les heures du chauffeur (8.51 h) ne doivent pas dépasser les heures moteur"
                            + " du bon (8.5 h) (RG35)");
            assertThat(bon.getChauffeur()).isNull();

            bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
            assertThat(bon.getHeuresChauffeur()).isEqualByComparingTo("8.5");
        }
    }

    @Nested
    @DisplayName("Montant HT (RG19, RG27, RG33)")
    class Montant {

        @Test
        @DisplayName("exemple du bon 0412 : 18,5 ha × 138,00 + 8,5 h × 31,00 = 2 816,50 €")
        void montantHT_exempleDocumentC() {
            BonTravail bon = bonMoissonneuse();
            bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));

            assertThat(bon.montantUtilisation()).isEqualByComparingTo("2553.00");
            assertThat(bon.montantChauffeur()).isEqualByComparingTo("263.50");
            assertThat(bon.montantHT()).isEqualByComparingTo("2816.50");
            assertThat(bon.montantHT().scale()).isEqualTo(2);
            assertThat(bon.montantCalculable()).isTrue();
        }

        @Test
        @DisplayName("sans chauffeur, le montant est celui de l'utilisation seule")
        void montantHT_sansChauffeur() {
            BonTravail bon = bonMoissonneuse();

            assertThat(bon.montantChauffeur()).isEqualByComparingTo("0.00");
            assertThat(bon.montantHT()).isEqualByComparingTo("2553.00");
        }

        @Test
        @DisplayName("le tarif appliqué est celui de l'année du bon, pas le plus récent (RG19)")
        void montantHT_tarifDeLAnneeDuBon() {
            BonTravail bon2027 = new BonTravail(NUM_BON, moissonneuse, redacteur, LocalDate.of(2027, 8, 14),
                    QUANTITE, DEPART, RETOUR);

            assertThat(bonMoissonneuse().montantHT()).isEqualByComparingTo("2553.00");
            assertThat(bon2027.montantHT()).isEqualByComparingTo("2775.00");
        }

        @Test
        @DisplayName("le montant est arrondi au centime (HALF_UP)")
        void montantHT_arrondiAuCentime() {
            BonTravail demiHectare = new BonTravail("0413", charrue, redacteur, DATE_BON,
                    new BigDecimal("0.5"), null, null);
            BonTravail tiersHectare = new BonTravail("0414", charrue, redacteur, DATE_BON,
                    new BigDecimal("0.33"), null, null);

            assertThat(demiHectare.montantHT()).isEqualByComparingTo("12.78");
            assertThat(tiersHectare.montantHT()).isEqualByComparingTo("8.43");
        }

        @Test
        @DisplayName("sans tarif pour l'année du bon, le montant est impossible à calculer")
        void montantHT_sansTarif_leveException() {
            BonTravail bon = new BonTravail(NUM_BON, moissonneuse, redacteur, LocalDate.of(2025, 8, 14),
                    QUANTITE, DEPART, RETOUR);

            assertThat(bon.montantCalculable()).isFalse();
            assertThatThrownBy(bon::montantHT)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aucun tarif pour la catégorie « Moissonneuse » en 2025");
        }

        @Test
        @DisplayName("sans taux horaire du chauffeur pour l'année du bon, le montant est impossible à calculer")
        void montantHT_sansTauxChauffeur_leveException() {
            BonTravail bon = new BonTravail(NUM_BON, moissonneuse, redacteur, LocalDate.of(2027, 8, 14),
                    QUANTITE, DEPART, RETOUR);
            bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));

            assertThat(bon.montantCalculable()).isFalse();
            assertThatThrownBy(bon::montantHT)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aucun taux horaire pour le salarié « S02 » en 2027");
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux bons de même numéro sont égaux ; toString n'affiche pas les relations")
        void equalsHashCodeToString() {
            BonTravail bon = bonMoissonneuse();
            BonTravail memeNumero = new BonTravail(NUM_BON, charrue, redacteur, DATE_BON, QUANTITE, null, null);

            assertThat(bon).isEqualTo(memeNumero).hasSameHashCodeAs(memeNumero).isNotEqualTo(bonCharrue());
            assertThat(bon.toString())
                    .isEqualTo("BonTravail{numBon='0412', dateBon=2026-08-14, quantiteRealisee=18.50}");
        }
    }
}

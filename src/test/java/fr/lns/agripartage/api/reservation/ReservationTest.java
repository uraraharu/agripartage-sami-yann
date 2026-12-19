package fr.lns.agripartage.api.reservation;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.personne.Personne;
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

class ReservationTest {

    private static final String NUM_RESERVATION = "R-0387";
    private static final LocalDateTime DATE_DEMANDE = LocalDateTime.of(2026, 8, 10, 9, 0);
    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 8, 13, 7, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 8, 14, 20, 0);

    private Personne responsable;
    private Personne demandeur;
    private Materiel moissonneuse;

    @BeforeEach
    void setUp() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Exploitation earl = new Exploitation("12345678900011", "EARL Mazaud",
                FormeJuridique.EARL, LocalDate.of(2021, 5, 10), 2);
        responsable = new Personne("Faure", "Paul", earl);
        demandeur = new Personne("Peyrat", "Jean", gaec);
        Categorie categorie = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        moissonneuse = new Automoteur("MOI-01", "Moissonneuse", categorie, responsable,
                300, new BigDecimal("2314.5"));
    }

    private Reservation reservationValide() {
        return new Reservation(NUM_RESERVATION, moissonneuse, demandeur, DATE_DEMANDE, DEBUT, FIN);
    }

    @Nested
    @DisplayName("Création (RG20 à RG23, RG13)")
    class Creation {

        @Test
        @DisplayName("une réservation valide est créée au statut demandée et rattachée au matériel")
        void creation_donneesValides_statutDemandeeEtAssociationBidirectionnelle() {
            Reservation reservation = reservationValide();

            assertThat(reservation.getNumReservation()).isEqualTo(NUM_RESERVATION);
            assertThat(reservation.getMateriel()).isSameAs(moissonneuse);
            assertThat(reservation.getDemandeur()).isSameAs(demandeur);
            assertThat(reservation.getDateDemande()).isEqualTo(DATE_DEMANDE);
            assertThat(reservation.getDebut()).isEqualTo(DEBUT);
            assertThat(reservation.getFin()).isEqualTo(FIN);
            assertThat(reservation.getStatut()).isEqualTo(EtatReservation.DEMANDEE);
            assertThat(reservation.dureeHeures()).isEqualByComparingTo("37.00");
            assertThat(moissonneuse.getReservations()).containsExactly(reservation);
        }

        @ParameterizedTest(name = "numéro refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"R-387", "R-00387", "R0387", "r-0387", "X-0387", "R-ABCD"})
        @DisplayName("un numéro hors format R-NNNN est refusé")
        void creation_numeroInvalide_leveException(String numero) {
            assertThatThrownBy(() -> new Reservation(numero, moissonneuse, demandeur, DATE_DEMANDE, DEBUT, FIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro de réservation doit respecter le format R-NNNN (ex. R-0387) : " + numero);
        }

        @Test
        @DisplayName("une fin antérieure ou égale au début est refusée (RG21)")
        void creation_finAnterieureOuEgaleDebut_leveException() {
            assertThatThrownBy(() -> new Reservation(NUM_RESERVATION, moissonneuse, demandeur, DATE_DEMANDE, DEBUT, DEBUT))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date de fin doit être postérieure à la date de début");

            assertThatThrownBy(() -> new Reservation(NUM_RESERVATION, moissonneuse, demandeur,
                    DATE_DEMANDE, DEBUT, DEBUT.minusHours(1)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date de fin doit être postérieure à la date de début");
            assertThat(moissonneuse.getReservations()).isEmpty();
        }

        @Test
        @DisplayName("un matériel nul, un demandeur nul ou une date manquante est refusé")
        void creation_champsObligatoiresAbsents_leveException() {
            assertThatThrownBy(() -> new Reservation(NUM_RESERVATION, null, demandeur, DATE_DEMANDE, DEBUT, FIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le matériel de la réservation est obligatoire");

            assertThatThrownBy(() -> new Reservation(NUM_RESERVATION, moissonneuse, null, DATE_DEMANDE, DEBUT, FIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le demandeur de la réservation est obligatoire");

            assertThatThrownBy(() -> new Reservation(NUM_RESERVATION, moissonneuse, demandeur, null, DEBUT, FIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date de demande est obligatoire");

            assertThatThrownBy(() -> new Reservation(NUM_RESERVATION, moissonneuse, demandeur, DATE_DEMANDE, null, FIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date de début est obligatoire");

            assertThatThrownBy(() -> new Reservation(NUM_RESERVATION, moissonneuse, demandeur, DATE_DEMANDE, DEBUT, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date de fin est obligatoire");
        }

        @Test
        @DisplayName("un matériel réformé ne peut pas être réservé (RG13)")
        void creation_materielReforme_leveException() {
            moissonneuse.setEtat(EtatMateriel.REFORME);

            assertThatThrownBy(ReservationTest.this::reservationValide)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel MOI-01 est réformé : il ne peut plus être réservé ni utilisé (RG13)");
            assertThat(moissonneuse.getReservations()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Chevauchement (RG25)")
    class Chevauchement {

        @Test
        @DisplayName("deux réservations sur le même matériel qui se recouvrent se chevauchent")
        void chevauche_memeMaterielPeriodesRecouvertes_vrai() {
            Reservation r1 = reservationValide();
            Reservation r2 = new Reservation("R-0388", moissonneuse, demandeur, DATE_DEMANDE.plusHours(1),
                    LocalDateTime.of(2026, 8, 14, 14, 0), LocalDateTime.of(2026, 8, 15, 18, 0));

            assertThat(r1.chevauche(r2)).isTrue();
            assertThat(r2.chevauche(r1)).isTrue();
        }

        @Test
        @DisplayName("deux périodes qui se touchent exactement à une borne ne se chevauchent pas")
        void chevauche_bornesJointives_faux() {
            Reservation r1 = reservationValide();
            Reservation r2 = new Reservation("R-0388", moissonneuse, demandeur, DATE_DEMANDE,
                    FIN, FIN.plusHours(5));

            assertThat(r1.chevauche(r2)).isFalse();
            assertThat(r2.chevauche(r1)).isFalse();
        }

        @Test
        @DisplayName("une réservation ne se chevauche pas avec elle-même, null ou un autre matériel")
        void chevauche_elleMemeNullOuAutreMateriel_faux() {
            Reservation r1 = reservationValide();
            Categorie categorie = new Categorie("Tracteur", UniteFacturation.HEURE);
            Materiel tracteur = new Automoteur("TRA-01", "Tracteur", categorie, responsable,
                    150, new BigDecimal("500.0"));
            Reservation surAutreMateriel = new Reservation("R-0388", tracteur, demandeur, DATE_DEMANDE, DEBUT, FIN);

            assertThat(r1.chevauche(r1)).isFalse();
            assertThat(r1.chevauche(null)).isFalse();
            assertThat(r1.chevauche(surAutreMateriel)).isFalse();
        }
    }

    @Nested
    @DisplayName("Confirmation (RG23, RG24, RG25)")
    class Confirmation {

        @Test
        @DisplayName("le responsable du matériel confirme une réservation demandée sur un matériel disponible")
        void confirmer_conditionsRemplies_passeAConfirmee() {
            Reservation reservation = reservationValide();

            reservation.confirmer(responsable);

            assertThat(reservation.getStatut()).isEqualTo(EtatReservation.CONFIRMEE);
        }

        @Test
        @DisplayName("seul le responsable du matériel peut confirmer (RG24)")
        void confirmer_nonResponsable_leveException() {
            Reservation reservation = reservationValide();

            assertThatThrownBy(() -> reservation.confirmer(demandeur))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Seul le responsable du matériel MOI-01 peut confirmer cette réservation (RG24)");
            assertThat(reservation.getStatut()).isEqualTo(EtatReservation.DEMANDEE);
        }

        @Test
        @DisplayName("confirmer avec un confirmateur nul est refusé")
        void confirmer_confirmateurNul_leveException() {
            Reservation reservation = reservationValide();

            assertThatThrownBy(() -> reservation.confirmer(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La personne qui confirme est obligatoire");
        }

        @Test
        @DisplayName("confirmer une réservation déjà confirmée ou annulée est refusé (RG23)")
        void confirmer_statutNonDemande_leveException() {
            Reservation r1 = reservationValide();
            r1.confirmer(responsable);

            assertThatThrownBy(() -> r1.confirmer(responsable))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Seule une réservation demandée peut être confirmée (RG23)");

            Reservation r2 = new Reservation("R-0388", moissonneuse, demandeur, DATE_DEMANDE,
                    FIN.plusDays(1), FIN.plusDays(2));
            r2.annuler();

            assertThatThrownBy(() -> r2.confirmer(responsable))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Seule une réservation demandée peut être confirmée (RG23)");
        }

        @Test
        @DisplayName("confirmer est refusé si le matériel n'est pas disponible")
        void confirmer_materielIndisponible_leveException() {
            Reservation reservation = reservationValide();
            moissonneuse.setEtat(EtatMateriel.EN_PANNE);

            assertThatThrownBy(() -> reservation.confirmer(responsable))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel MOI-01 n'est pas disponible (RG12, RG13)");
            assertThat(reservation.getStatut()).isEqualTo(EtatReservation.DEMANDEE);
        }

        @Test
        @DisplayName("confirmer est refusé si une autre réservation confirmée du même matériel la chevauche (RG25)")
        void confirmer_chevauchementConfirme_leveException() {
            Reservation r1 = reservationValide();
            r1.confirmer(responsable);
            Reservation r2 = new Reservation("R-0388", moissonneuse, demandeur, DATE_DEMANDE.plusHours(1),
                    LocalDateTime.of(2026, 8, 14, 14, 0), LocalDateTime.of(2026, 8, 15, 18, 0));

            assertThatThrownBy(() -> r2.confirmer(responsable))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Ce créneau chevauche déjà une réservation confirmée sur le matériel MOI-01 (RG25)");
            assertThat(r2.getStatut()).isEqualTo(EtatReservation.DEMANDEE);
        }

        @Test
        @DisplayName("une réservation demandée ou annulée qui chevauche n'empêche pas la confirmation")
        void confirmer_chevauchementNonConfirme_accepte() {
            Reservation demandeeChevauchante = reservationValide();
            Reservation annuleeChevauchante = new Reservation("R-0388", moissonneuse, demandeur, DATE_DEMANDE,
                    DEBUT, FIN);
            annuleeChevauchante.annuler();
            Reservation aConfirmer = new Reservation("R-0389", moissonneuse, demandeur, DATE_DEMANDE.plusHours(2),
                    DEBUT.plusHours(1), FIN);

            aConfirmer.confirmer(responsable);

            assertThat(aConfirmer.getStatut()).isEqualTo(EtatReservation.CONFIRMEE);
            assertThat(demandeeChevauchante.getStatut()).isEqualTo(EtatReservation.DEMANDEE);
        }
    }

    @Nested
    @DisplayName("Annulation et modification de période (RG21, RG23)")
    class AnnulationEtPeriode {

        @Test
        @DisplayName("une réservation demandée ou confirmée peut être annulée")
        void annuler_demandeeOuConfirmee_passeAAnnulee() {
            Reservation r1 = reservationValide();
            r1.annuler();
            assertThat(r1.getStatut()).isEqualTo(EtatReservation.ANNULEE);

            Reservation r2 = new Reservation("R-0388", moissonneuse, demandeur, DATE_DEMANDE,
                    FIN.plusDays(1), FIN.plusDays(2));
            r2.confirmer(responsable);
            r2.annuler();
            assertThat(r2.getStatut()).isEqualTo(EtatReservation.ANNULEE);
        }

        @Test
        @DisplayName("annuler une réservation déjà annulée est refusé")
        void annuler_dejaAnnulee_leveException() {
            Reservation reservation = reservationValide();
            reservation.annuler();

            assertThatThrownBy(reservation::annuler)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La réservation R-0387 est déjà annulée");
        }

        @Test
        @DisplayName("une réservation ayant donné lieu à un bon ne peut plus être annulée (RG26)")
        void annuler_avecBon_leveException() {
            Reservation reservation = reservationValide();
            reservation.confirmer(responsable);
            BonTravail bon = new BonTravail("0412", moissonneuse, demandeur, FIN.toLocalDate(),
                    new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));
            bon.rattacherReservation(reservation);

            assertThatThrownBy(reservation::annuler)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La réservation R-0387 a donné lieu à un bon de travail : elle ne peut plus être"
                            + " annulée (RG26)");
            assertThat(reservation.getStatut()).isEqualTo(EtatReservation.CONFIRMEE);
        }

        @Test
        @DisplayName("les bons d'une réservation ne sont pas modifiables de l'extérieur et restent cohérents")
        void bons_listeNonModifiableEtLienControle() {
            Reservation reservation = reservationValide();
            reservation.confirmer(responsable);
            BonTravail bon = new BonTravail("0412", moissonneuse, demandeur, FIN.toLocalDate(),
                    new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));

            assertThatThrownBy(() -> reservation.ajouterBon(bon))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon 0412 n'est pas rattaché à cette réservation");
            bon.rattacherReservation(reservation);
            reservation.ajouterBon(bon);
            assertThat(reservation.getBons()).containsExactly(bon);
            assertThatThrownBy(() -> reservation.getBons().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> reservation.retirerBon(bon))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon 0412 est encore rattaché à cette réservation");
            assertThatThrownBy(() -> reservation.ajouterBon(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("la période peut être modifiée tant que la réservation est demandée")
        void modifierPeriode_demandee_metAJour() {
            Reservation reservation = reservationValide();
            LocalDateTime nouveauDebut = DEBUT.plusDays(1);
            LocalDateTime nouvelleFin = FIN.plusDays(1);

            reservation.modifierPeriode(nouveauDebut, nouvelleFin);

            assertThat(reservation.getDebut()).isEqualTo(nouveauDebut);
            assertThat(reservation.getFin()).isEqualTo(nouvelleFin);
        }

        @Test
        @DisplayName("modifier la période d'une réservation confirmée ou annulée est refusé")
        void modifierPeriode_statutNonDemande_leveException() {
            Reservation reservation = reservationValide();
            reservation.confirmer(responsable);

            assertThatThrownBy(() -> reservation.modifierPeriode(DEBUT.plusDays(1), FIN.plusDays(1)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Seule une réservation demandée peut voir sa période modifiée");
            assertThat(reservation.getDebut()).isEqualTo(DEBUT);
        }
    }

    @Nested
    @DisplayName("Identité et libellés")
    class Identite {

        @Test
        @DisplayName("deux réservations de même numéro sont égales")
        void equals_memeNumero_egales() {
            Reservation r1 = reservationValide();
            Reservation r2 = new Reservation(NUM_RESERVATION, moissonneuse, demandeur, DATE_DEMANDE,
                    DEBUT.plusDays(2), FIN.plusDays(2));

            assertThat(r1).isEqualTo(r2).hasSameHashCodeAs(r2);
        }

        @Test
        @DisplayName("toString n'affiche pas les relations paresseuses")
        void toString_sansRelations() {
            assertThat(reservationValide().toString())
                    .contains(NUM_RESERVATION, "DEMANDEE")
                    .doesNotContain("Moissonneuse")
                    .doesNotContain("Peyrat");
        }

        @Test
        @DisplayName("les libellés de l'état reprennent le dictionnaire")
        void etatReservation_libelles() {
            assertThat(EtatReservation.DEMANDEE.getLibelle()).isEqualTo("demandée");
            assertThat(EtatReservation.CONFIRMEE.getLibelle()).isEqualTo("confirmée");
            assertThat(EtatReservation.ANNULEE.getLibelle()).isEqualTo("annulée");
        }
    }
}

package fr.lns.agripartage.api.reservation;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.MaterielRepository;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final String NUM_RESERVATION = "R-0387";
    private static final String NUM_INVENTAIRE = "MOI-01";
    private static final LocalDateTime DATE_DEMANDE = LocalDateTime.of(2026, 8, 10, 9, 0);
    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 8, 13, 7, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 8, 14, 20, 0);

    @Mock
    private ReservationRepository repository;

    @Mock
    private MaterielRepository materielRepository;

    @Mock
    private PersonneService personneService;

    @InjectMocks
    private ReservationService service;

    private static Exploitation gaec() {
        return new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
    }

    private static Personne personne(String nom, String prenom) {
        return new Personne(nom, prenom, gaec());
    }

    private static Materiel moissonneuse(Personne responsable) {
        return new Automoteur(NUM_INVENTAIRE, "Moissonneuse",
                new Categorie("Moissonneuse", UniteFacturation.HECTARE),
                responsable, 300, new BigDecimal("2314.5"));
    }

    private static Reservation reservation(Materiel materiel, Personne demandeur) {
        return new Reservation(NUM_RESERVATION, materiel, demandeur, DATE_DEMANDE, DEBUT, FIN);
    }

    @Test
    @DisplayName("lister trie les réservations par date de demande (RG22)")
    void lister_trieParDateDemande() {
        Personne resp = personne("Faure", "Paul");
        List<Reservation> reservations = List.of(reservation(moissonneuse(resp), personne("Peyrat", "Jean")));
        when(repository.findAll(Sort.by("dateDemande"))).thenReturn(reservations);

        assertThat(service.lister()).isSameAs(reservations);
    }

    @Test
    @DisplayName("listerParMateriel vérifie l'existence du matériel")
    void listerParMateriel_renvoieReservations() {
        Personne resp = personne("Faure", "Paul");
        Materiel materiel = moissonneuse(resp);
        List<Reservation> reservations = List.of(reservation(materiel, personne("Peyrat", "Jean")));
        when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(materiel));
        when(repository.findByMaterielNumInventaireOrderByDateDemandeAsc(NUM_INVENTAIRE)).thenReturn(reservations);

        assertThat(service.listerParMateriel(NUM_INVENTAIRE)).isSameAs(reservations);
    }

    @Test
    @DisplayName("trouver lève une exception si le numéro est inconnu")
    void trouver_numeroInconnu_leveException() {
        when(repository.findAvecDetailsByNumReservation(NUM_RESERVATION)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(NUM_RESERVATION))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Aucune réservation avec le numéro R-0387");
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("une réservation valide est enregistrée au statut DEMANDEE en ignorant le statut du DTO")
        void creer_valide_enregistreAuStatutDemandee() {
            Personne resp = personne("Faure", "Paul");
            Personne demandeur = personne("Peyrat", "Jean");
            Materiel materiel = moissonneuse(resp);
            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(materiel));
            when(personneService.trouver(2)).thenReturn(demandeur);
            when(repository.existsById(NUM_RESERVATION)).thenReturn(false);
            when(repository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

            Reservation creee = service.creer(new ReservationDTO(
                    NUM_RESERVATION, DATE_DEMANDE, DEBUT, FIN, EtatReservation.CONFIRMEE, NUM_INVENTAIRE, 2, null));

            assertThat(creee.getNumReservation()).isEqualTo(NUM_RESERVATION);
            assertThat(creee.getStatut()).isEqualTo(EtatReservation.DEMANDEE);
            assertThat(creee.getDateDemande()).isEqualTo(DATE_DEMANDE);
        }

        @Test
        @DisplayName("un numéro de réservation déjà existant est refusé")
        void creer_numeroExistant_leveException() {
            Personne resp = personne("Faure", "Paul");
            Personne demandeur = personne("Peyrat", "Jean");
            Materiel materiel = moissonneuse(resp);
            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(materiel));
            when(personneService.trouver(2)).thenReturn(demandeur);
            when(repository.existsById(NUM_RESERVATION)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(new ReservationDTO(
                    NUM_RESERVATION, DATE_DEMANDE, DEBUT, FIN, null, NUM_INVENTAIRE, 2, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une réservation avec le numéro R-0387 existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("un numéro d'inventaire ou demandeur absent est refusé")
        void creer_identifiantsAbsents_leveException() {
            assertThatThrownBy(() -> service.creer(new ReservationDTO(
                    NUM_RESERVATION, DATE_DEMANDE, DEBUT, FIN, null, " ", 2, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro d'inventaire du matériel est obligatoire");

            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(moissonneuse(personne("Faure", "Paul"))));
            assertThatThrownBy(() -> service.creer(new ReservationDTO(
                    NUM_RESERVATION, DATE_DEMANDE, DEBUT, FIN, null, NUM_INVENTAIRE, null, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'identifiant du demandeur est obligatoire");
        }
    }

    @Nested
    @DisplayName("Modification, confirmation, annulation et suppression")
    class Transitions {

        @Test
        @DisplayName("modifier met à jour la période d'une réservation demandée")
        void modifier_periodeValide_metAJour() {
            Personne resp = personne("Faure", "Paul");
            Personne demandeur = personne("Peyrat", "Jean");
            Reservation existante = reservation(moissonneuse(resp), demandeur);
            when(repository.findAvecDetailsByNumReservation(NUM_RESERVATION)).thenReturn(Optional.of(existante));

            Reservation modifiee = service.modifier(NUM_RESERVATION, new ReservationDTO(
                    null, null, DEBUT.plusDays(1), FIN.plusDays(1), null, NUM_INVENTAIRE, null, null));

            assertThat(modifiee.getDebut()).isEqualTo(DEBUT.plusDays(1));
            assertThat(modifiee.getFin()).isEqualTo(FIN.plusDays(1));
        }

        @Test
        @DisplayName("modifier avec un numéro du corps différent de l'URL est refusé")
        void modifier_numeroIncoherent_leveException() {
            assertThatThrownBy(() -> service.modifier(NUM_RESERVATION, new ReservationDTO(
                    "R-0999", null, DEBUT, FIN, null, NUM_INVENTAIRE, 2, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro de réservation du corps (R-0999) ne correspond pas à celui de l'URL (R-0387)");
            verify(repository, never()).findAvecDetailsByNumReservation(any());
        }

        @Test
        @DisplayName("modifier tente de changer le matériel ou le statut est refusé")
        void modifier_champFigeModifie_leveException() {
            Personne resp = personne("Faure", "Paul");
            Reservation existante = reservation(moissonneuse(resp), personne("Peyrat", "Jean"));
            when(repository.findAvecDetailsByNumReservation(NUM_RESERVATION)).thenReturn(Optional.of(existante));

            assertThatThrownBy(() -> service.modifier(NUM_RESERVATION, new ReservationDTO(
                    null, null, DEBUT, FIN, null, "TRA-01", null, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel d'une réservation ne peut pas être modifié");

            assertThatThrownBy(() -> service.modifier(NUM_RESERVATION, new ReservationDTO(
                    null, null, DEBUT, FIN, EtatReservation.CONFIRMEE, null, null, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le statut d'une réservation se modifie via les opérations confirmer ou annuler (RG23)");
        }

        @Test
        @DisplayName("confirmer délègue à l'entité avec la personne confirmante (RG24)")
        void confirmer_parResponsable_confirme() {
            Personne resp = personne("Faure", "Paul");
            Reservation existante = reservation(moissonneuse(resp), personne("Peyrat", "Jean"));
            when(repository.findAvecDetailsByNumReservation(NUM_RESERVATION)).thenReturn(Optional.of(existante));
            when(personneService.trouver(1)).thenReturn(resp);

            Reservation confirmee = service.confirmer(NUM_RESERVATION, 1);

            assertThat(confirmee.getStatut()).isEqualTo(EtatReservation.CONFIRMEE);
        }

        @Test
        @DisplayName("annuler passe la réservation à ANNULEE")
        void annuler_demandee_annule() {
            Reservation existante = reservation(moissonneuse(personne("Faure", "Paul")), personne("Peyrat", "Jean"));
            when(repository.findAvecDetailsByNumReservation(NUM_RESERVATION)).thenReturn(Optional.of(existante));

            assertThat(service.annuler(NUM_RESERVATION).getStatut()).isEqualTo(EtatReservation.ANNULEE);
        }

        @Test
        @DisplayName("supprimer supprime la réservation trouvée")
        void supprimer_existante_supprime() {
            Reservation existante = reservation(moissonneuse(personne("Faure", "Paul")), personne("Peyrat", "Jean"));
            when(repository.findAvecDetailsByNumReservation(NUM_RESERVATION)).thenReturn(Optional.of(existante));

            service.supprimer(NUM_RESERVATION);

            verify(repository).delete(existante);
        }
    }
}

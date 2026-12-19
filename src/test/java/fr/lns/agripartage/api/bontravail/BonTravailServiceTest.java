package fr.lns.agripartage.api.bontravail;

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
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.api.reservation.ReservationService;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieService;
import org.junit.jupiter.api.BeforeEach;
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
class BonTravailServiceTest {

    private static final String NUM_BON = "0412";
    private static final String NUM_INVENTAIRE = "MOI-01";
    private static final LocalDate DATE_BON = LocalDate.of(2026, 8, 14);
    private static final BigDecimal QUANTITE = new BigDecimal("18.5");
    private static final BigDecimal DEPART = new BigDecimal("2314.5");
    private static final BigDecimal RETOUR = new BigDecimal("2323.0");
    private static final int ID_REDACTEUR = 2;

    @Mock
    private BonTravailRepository repository;

    @Mock
    private MaterielRepository materielRepository;

    @Mock
    private PersonneService personneService;

    @Mock
    private ReservationService reservationService;

    @Mock
    private SalarieService salarieService;

    @InjectMocks
    private BonTravailService service;

    private Personne responsable;
    private Personne redacteur;
    private Materiel moissonneuse;
    private Salarie chauffeur;

    @BeforeEach
    void setUp() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        responsable = new Personne("Faure", "Paul", gaec);
        redacteur = new Personne("Peyrat", "Jean", gaec);
        Categorie categorie = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        categorie.ajouterTarif(2026, new BigDecimal("138.00"));
        moissonneuse = new Automoteur(NUM_INVENTAIRE, "Moissonneuse", categorie, responsable,
                300, new BigDecimal("2314.5"));
        chauffeur = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        chauffeur.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
    }

    private BonTravail bon() {
        return new BonTravail(NUM_BON, moissonneuse, redacteur, DATE_BON, QUANTITE, DEPART, RETOUR);
    }

    private Reservation reservationConfirmee() {
        Reservation reservation = new Reservation("R-0387", moissonneuse, redacteur,
                LocalDateTime.of(2026, 8, 10, 9, 0),
                LocalDateTime.of(2026, 8, 13, 7, 0),
                LocalDateTime.of(2026, 8, 14, 20, 0));
        reservation.confirmer(responsable);
        return reservation;
    }

    private static BonTravailDTO dto(String numBon, BigDecimal quantite, String numInventaire, Integer idRedacteur,
                                     String numReservation, String matricule, BigDecimal heures) {
        return new BonTravailDTO(numBon, DATE_BON, quantite, "Coussac-Bonneval", null, DEPART, RETOUR,
                numInventaire, idRedacteur, numReservation, matricule, heures, null, null, null);
    }

    @Nested
    @DisplayName("Lecture")
    class Lecture {

        @Test
        @DisplayName("lister trie par date puis numéro")
        void lister_trieParDate() {
            List<BonTravail> bons = List.of(bon());
            when(repository.findAll(Sort.by("dateBon", "numBon"))).thenReturn(bons);

            assertThat(service.lister()).isSameAs(bons);
        }

        @Test
        @DisplayName("listerParMateriel vérifie l'existence du matériel")
        void listerParMateriel_materielConnu_renvoieBons() {
            List<BonTravail> bons = List.of(bon());
            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(moissonneuse));
            when(repository.findByMaterielNumInventaireOrderByDateBonAscNumBonAsc(NUM_INVENTAIRE)).thenReturn(bons);

            assertThat(service.listerParMateriel(" MOI-01 ")).isSameAs(bons);
        }

        @Test
        @DisplayName("listerParMateriel d'un matériel inconnu lève une exception")
        void listerParMateriel_materielInconnu_leveException() {
            when(materielRepository.findById("XXX-99")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.listerParMateriel("XXX-99"))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucun matériel avec le numéro XXX-99");
        }

        @Test
        @DisplayName("trouver un numéro inconnu lève une exception")
        void trouver_inconnu_leveException() {
            when(repository.findAvecDetailsByNumBon("9999")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.trouver("9999"))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucun bon de travail avec le numéro 9999");
        }
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("un bon complet est créé avec sa réservation et son chauffeur")
        void creer_bonComplet_enregistre() {
            Reservation reservation = reservationConfirmee();
            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(moissonneuse));
            when(personneService.trouver(ID_REDACTEUR)).thenReturn(redacteur);
            when(repository.existsById(NUM_BON)).thenReturn(false);
            when(reservationService.trouver("R-0387")).thenReturn(reservation);
            when(salarieService.trouver("S02")).thenReturn(chauffeur);
            when(repository.save(any(BonTravail.class))).thenAnswer(invocation -> invocation.getArgument(0));

            BonTravail bon = service.creer(dto(NUM_BON, QUANTITE, NUM_INVENTAIRE, ID_REDACTEUR,
                    "R-0387", "S02", new BigDecimal("8.5")));

            assertThat(bon.getNumBon()).isEqualTo(NUM_BON);
            assertThat(bon.getCommuneTravail()).isEqualTo("Coussac-Bonneval");
            assertThat(bon.getReservation()).isSameAs(reservation);
            assertThat(reservation.getBons()).containsExactly(bon);
            assertThat(bon.getChauffeur()).isSameAs(chauffeur);
            assertThat(bon.montantHT()).isEqualByComparingTo("2816.50");
        }

        @Test
        @DisplayName("un numéro déjà utilisé est refusé, rien n'est enregistré")
        void creer_numeroExistant_leveException() {
            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(moissonneuse));
            when(personneService.trouver(ID_REDACTEUR)).thenReturn(redacteur);
            when(repository.existsById(NUM_BON)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(dto(NUM_BON, QUANTITE, NUM_INVENTAIRE, ID_REDACTEUR,
                    null, null, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Un bon de travail avec le numéro 0412 existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("le matériel et la personne sont obligatoires")
        void creer_sansMaterielOuRedacteur_leveException() {
            assertThatThrownBy(() -> service.creer(dto(NUM_BON, QUANTITE, " ", ID_REDACTEUR, null, null, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro d'inventaire du matériel est obligatoire");

            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(moissonneuse));
            assertThatThrownBy(() -> service.creer(dto(NUM_BON, QUANTITE, NUM_INVENTAIRE, null, null, null, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'identifiant de la personne qui remplit le bon est obligatoire");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("des heures chauffeur sans chauffeur sont refusées (RG33)")
        void creer_heuresSansChauffeur_leveException() {
            when(materielRepository.findById(NUM_INVENTAIRE)).thenReturn(Optional.of(moissonneuse));
            when(personneService.trouver(ID_REDACTEUR)).thenReturn(redacteur);
            when(repository.existsById(NUM_BON)).thenReturn(false);

            assertThatThrownBy(() -> service.creer(dto(NUM_BON, QUANTITE, NUM_INVENTAIRE, ID_REDACTEUR,
                    null, null, new BigDecimal("8.5"))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Les heures du chauffeur ne peuvent être renseignées sans chauffeur (RG33)");
            verify(repository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Modification")
    class Modification {

        @Test
        @DisplayName("la quantité est corrigée, la réservation et le chauffeur retirés s'ils sont absents du DTO")
        void modifier_valeursValides_appliquees() {
            BonTravail bon = bon();
            Reservation reservation = reservationConfirmee();
            bon.rattacherReservation(reservation);
            bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
            when(repository.findAvecDetailsByNumBon(NUM_BON)).thenReturn(Optional.of(bon));

            BonTravail modifie = service.modifier(NUM_BON,
                    dto(null, new BigDecimal("20"), NUM_INVENTAIRE, null, null, null, null));

            assertThat(modifie.getQuantiteRealisee()).isEqualByComparingTo("20.00");
            assertThat(modifie.getReservation()).isNull();
            assertThat(reservation.getBons()).isEmpty();
            assertThat(modifie.getChauffeur()).isNull();
            assertThat(modifie.getHeuresChauffeur()).isNull();
        }

        @Test
        @DisplayName("garder la même réservation ne recharge pas la réservation")
        void modifier_memeReservation_conservee() {
            BonTravail bon = bon();
            Reservation reservation = reservationConfirmee();
            bon.rattacherReservation(reservation);
            when(repository.findAvecDetailsByNumBon(NUM_BON)).thenReturn(Optional.of(bon));
            when(salarieService.trouver("S02")).thenReturn(chauffeur);

            service.modifier(NUM_BON, dto(NUM_BON, QUANTITE, null, null, "R-0387", "S02", new BigDecimal("8")));

            assertThat(bon.getReservation()).isSameAs(reservation);
            assertThat(bon.getHeuresChauffeur()).isEqualByComparingTo("8.00");
            verify(reservationService, never()).trouver(any());
        }

        @Test
        @DisplayName("un numéro du corps différent de celui de l'URL est refusé")
        void modifier_numeroIncoherent_leveException() {
            assertThatThrownBy(() -> service.modifier(NUM_BON,
                    dto("0413", QUANTITE, null, null, null, null, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro de bon du corps (0413) ne correspond pas à celui de l'URL (0412)");
        }

        @Test
        @DisplayName("le matériel et la personne qui a rempli le bon sont figés (RG28)")
        void modifier_champsFiges_leveException() {
            BonTravail bon = bon();
            when(repository.findAvecDetailsByNumBon(NUM_BON)).thenReturn(Optional.of(bon));

            assertThatThrownBy(() -> service.modifier(NUM_BON,
                    dto(null, QUANTITE, "TRA-01", null, null, null, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel d'un bon de travail ne peut pas être modifié (RG28)");
            assertThatThrownBy(() -> service.modifier(NUM_BON,
                    dto(null, QUANTITE, null, 99, null, null, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La personne qui a rempli un bon de travail ne peut pas être modifiée (RG28)");
            assertThat(bon.getQuantiteRealisee()).isEqualByComparingTo("18.50");
        }
    }

    @Test
    @DisplayName("supprimer détache le bon de sa réservation puis le supprime")
    void supprimer_detacheReservationEtSupprime() {
        BonTravail bon = bon();
        Reservation reservation = reservationConfirmee();
        bon.rattacherReservation(reservation);
        when(repository.findAvecDetailsByNumBon(NUM_BON)).thenReturn(Optional.of(bon));

        service.supprimer(NUM_BON);

        assertThat(reservation.getBons()).isEmpty();
        verify(repository).delete(bon);
    }
}

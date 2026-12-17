package fr.lns.agripartage.api.reservation;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.CategorieRepository;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationRepository;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.MaterielRepository;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ReservationRepositoryTest {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private MaterielRepository materielRepository;

    @Autowired
    private CategorieRepository categorieRepository;

    @Autowired
    private ExploitationRepository exploitationRepository;

    @Autowired
    private PersonneRepository personneRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Materiel moissonneuse;
    private Personne demandeur;

    @BeforeEach
    void setUp() {
        Exploitation gaec = exploitationRepository.save(new Exploitation(
                "81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
        Personne responsable = personneRepository.save(new Personne("Faure", "Paul", gaec));
        demandeur = personneRepository.save(new Personne("Peyrat", "Jean", gaec));
        Categorie categorie = categorieRepository.save(new Categorie("Moissonneuse", UniteFacturation.HECTARE));
        moissonneuse = materielRepository.save(new Automoteur(
                "MOI-01", "Moissonneuse", categorie, responsable, 300, new BigDecimal("2314.5")));
    }

    @Test
    @DisplayName("findByMaterielNumInventaireOrderByDateDemandeAsc trie les réservations par date de demande (RG22)")
    void findByMateriel_trieParDateDemande() {
        reservationRepository.save(new Reservation("R-0388", moissonneuse, demandeur,
                LocalDateTime.of(2026, 8, 11, 10, 0),
                LocalDateTime.of(2026, 8, 15, 8, 0),
                LocalDateTime.of(2026, 8, 15, 18, 0)));
        reservationRepository.save(new Reservation("R-0387", moissonneuse, demandeur,
                LocalDateTime.of(2026, 8, 10, 9, 0),
                LocalDateTime.of(2026, 8, 13, 7, 0),
                LocalDateTime.of(2026, 8, 14, 20, 0)));

        entityManager.flush();
        entityManager.clear();

        assertThat(reservationRepository.findByMaterielNumInventaireOrderByDateDemandeAsc("MOI-01"))
                .extracting(Reservation::getNumReservation)
                .containsExactly("R-0387", "R-0388");
    }

    @Test
    @DisplayName("findAvecDetailsByNumReservation charge la réservation et l'association bidirectionnelle avec Materiel")
    void findAvecDetails_chargeRelationsEtAssociationMateriel() {
        reservationRepository.save(new Reservation("R-0387", moissonneuse, demandeur,
                LocalDateTime.of(2026, 8, 10, 9, 0),
                LocalDateTime.of(2026, 8, 13, 7, 0),
                LocalDateTime.of(2026, 8, 14, 20, 0)));

        entityManager.flush();
        entityManager.clear();

        Reservation relue = reservationRepository.findAvecDetailsByNumReservation("R-0387").orElseThrow();
        assertThat(relue.getMateriel().getNumInventaire()).isEqualTo("MOI-01");
        assertThat(relue.getDemandeur().getId()).isEqualTo(demandeur.getId());
        assertThat(materielRepository.findById("MOI-01").orElseThrow().getReservations())
                .extracting(Reservation::getNumReservation)
                .containsExactly("R-0387");
    }
}

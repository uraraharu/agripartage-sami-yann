package fr.lns.agripartage.api.bontravail;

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
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.api.reservation.ReservationRepository;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class BonTravailRepositoryTest {

    @Autowired
    private BonTravailRepository repository;

    @Autowired
    private MaterielRepository materielRepository;

    @Autowired
    private CategorieRepository categorieRepository;

    @Autowired
    private ExploitationRepository exploitationRepository;

    @Autowired
    private PersonneRepository personneRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private SalarieRepository salarieRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Materiel moissonneuse;
    private Personne redacteur;
    private Reservation reservation;
    private Salarie chauffeur;

    @BeforeEach
    void setUp() {
        Exploitation gaec = exploitationRepository.save(new Exploitation(
                "81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
        Personne responsable = personneRepository.save(new Personne("Faure", "Paul", gaec));
        redacteur = personneRepository.save(new Personne("Peyrat", "Jean", gaec));
        Categorie categorie = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        categorie.ajouterTarif(2026, new BigDecimal("138.00"));
        categorie = categorieRepository.save(categorie);
        moissonneuse = materielRepository.save(new Automoteur(
                "MOI-01", "Moissonneuse", categorie, responsable, 300, new BigDecimal("2314.5")));
        reservation = new Reservation("R-0387", moissonneuse, redacteur,
                LocalDateTime.of(2026, 8, 10, 9, 0),
                LocalDateTime.of(2026, 8, 13, 7, 0),
                LocalDateTime.of(2026, 8, 14, 20, 0));
        reservation.confirmer(responsable);
        reservation = reservationRepository.save(reservation);
        Salarie salarie = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        salarie.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        chauffeur = salarieRepository.save(salarie);
    }

    private BonTravail bon(String numero, LocalDate date) {
        return new BonTravail(numero, moissonneuse, redacteur, date, new BigDecimal("18.5"),
                new BigDecimal("2314.5"), new BigDecimal("2323.0"));
    }

    @Test
    @DisplayName("un bon complet est relu avec sa réservation, son chauffeur et son montant HT (exemple 0412)")
    void enregistrer_puisRelire_bonComplet() {
        BonTravail bon = bon("0412", LocalDate.of(2026, 8, 14));
        bon.setCommuneTravail("Coussac-Bonneval");
        bon.rattacherReservation(reservation);
        bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
        repository.save(bon);
        entityManager.flush();
        entityManager.clear();

        BonTravail relu = repository.findAvecDetailsByNumBon("0412").orElseThrow();

        assertThat(relu.getMateriel().getNumInventaire()).isEqualTo("MOI-01");
        assertThat(relu.getRedacteur().getId()).isEqualTo(redacteur.getId());
        assertThat(relu.getReservation().getNumReservation()).isEqualTo("R-0387");
        assertThat(relu.getReservation().getBons()).containsExactly(relu);
        assertThat(relu.getChauffeur().getMatricule()).isEqualTo("S02");
        assertThat(relu.getCommuneTravail()).isEqualTo("Coussac-Bonneval");
        assertThat(relu.heuresMoteur()).isEqualByComparingTo("8.5");
        assertThat(relu.montantHT()).isEqualByComparingTo("2816.50");
    }

    @Test
    @DisplayName("un bon relu par une association paresseuse reconnaît toujours son automoteur (RG30)")
    void relireViaProxy_materielReconnuCommeAutomoteur() {
        repository.save(bon("0412", LocalDate.of(2026, 8, 14)));
        entityManager.flush();
        entityManager.clear();

        BonTravail relu = entityManager.find(BonTravail.class, "0412");

        assertThat(relu.getMateriel().estAutomoteur()).isTrue();
        assertThatThrownBy(() -> relu.modifierRealisation(LocalDate.of(2026, 8, 14), BigDecimal.ONE, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Les compteurs de départ et de retour sont obligatoires pour un automoteur (RG30)");
    }

    @Test
    @DisplayName("les bons d'un matériel sont triés par date puis par numéro")
    void findByMateriel_trieParDateEtNumero() {
        repository.save(bon("0415", LocalDate.of(2026, 8, 14)));
        repository.save(bon("0413", LocalDate.of(2026, 8, 14)));
        repository.save(bon("0420", LocalDate.of(2026, 8, 2)));
        entityManager.flush();
        entityManager.clear();

        List<BonTravail> bons = repository.findByMaterielNumInventaireOrderByDateBonAscNumBonAsc("MOI-01");
        List<BonTravail> tous = repository.findAll(Sort.by("dateBon", "numBon"));

        assertThat(bons).extracting(BonTravail::getNumBon).containsExactly("0420", "0413", "0415");
        assertThat(tous).extracting(BonTravail::getNumBon).containsExactly("0420", "0413", "0415");
        assertThat(repository.findByMaterielNumInventaireOrderByDateBonAscNumBonAsc("TRA-01")).isEmpty();
    }
}

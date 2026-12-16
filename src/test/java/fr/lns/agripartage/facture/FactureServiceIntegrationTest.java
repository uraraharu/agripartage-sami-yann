package fr.lns.agripartage.facture;

import fr.lns.agripartage.bontravail.BonTravail;
import fr.lns.agripartage.bontravail.BonTravailService;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.categorie.UniteFacturation;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.exploitation.ExploitationService;
import fr.lns.agripartage.exploitation.FormeJuridique;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.personne.Personne;
import fr.lns.agripartage.personne.PersonneService;
import fr.lns.agripartage.reservation.ReservationService;
import fr.lns.agripartage.salarie.SalarieService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Service réel sur H2 : vérifie ce que les mocks ne voient pas (merge de save(), liens bon → facture). */
@DataJpaTest
@Import({FactureService.class, ExploitationService.class, BonTravailService.class, PersonneService.class,
        ReservationService.class, SalarieService.class})
class FactureServiceIntegrationTest {

    @Autowired
    private FactureService service;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        Exploitation gaec = entityManager.persist(new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
        Personne jean = entityManager.persist(new Personne("Peyrat", "Jean", gaec));
        Categorie categorie = new Categorie("Broyeur", UniteFacturation.HEURE);
        categorie.ajouterTarif(2026, new BigDecimal("46.00"));
        entityManager.persist(categorie);
        OutilAttele broyeur = entityManager.persist(new OutilAttele("BRO-01", "Broyeur", categorie, jean,
                new BigDecimal("2.50"), 90));
        entityManager.persist(new BonTravail("0398", broyeur, jean, LocalDate.of(2026, 8, 3),
                new BigDecimal("3"), null, null));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("creer enregistre la facture et son lien avec les bons")
    void creer_puisRelire_bonFacture() {
        service.creer(new FactureDTO("2026-0214", LocalDate.of(2026, 9, 5), YearMonth.of(2026, 8),
                "81234567800019", List.of("0398"), null, null, null, null, null, null, null, null, null));
        entityManager.flush();
        entityManager.clear();

        Facture relue = service.trouver("2026-0214");

        assertThat(relue.getBons()).extracting(BonTravail::getNumBon).containsExactly("0398");
        assertThat(relue.totalTTC()).isEqualByComparingTo("165.60");
        assertThat(entityManager.find(BonTravail.class, "0398").getFacture().getNumFacture())
                .isEqualTo("2026-0214");
    }
}

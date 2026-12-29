package fr.lns.agripartage;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.CategorieRepository;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationRepository;
import fr.lns.agripartage.api.facture.Facture;
import fr.lns.agripartage.api.facture.FactureRepository;
import fr.lns.agripartage.api.facture.StatutFacture;
import fr.lns.agripartage.api.intervention.Intervention;
import fr.lns.agripartage.api.intervention.InterventionRepository;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie les migrations Flyway (V1 schéma + V2 jeu de démonstration) avec {@code ddl-auto=validate}
 * sur H2 et la cohérence des données issues des documents A à E.
 */
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:agripartage_demo;DB_CLOSE_DELAY=-1",
        "spring.flyway.locations=classpath:db/migration,classpath:db/demo"
})
@Transactional
class MigrationFlywayTest {

    @Autowired
    private ExploitationRepository exploitationRepository;

    @Autowired
    private PersonneRepository personneRepository;

    @Autowired
    private CategorieRepository categorieRepository;

    @Autowired
    private InterventionRepository interventionRepository;

    @Autowired
    private FactureRepository factureRepository;

    @Test
    @DisplayName("Charge le jeu de démonstration des documents A à E et conserve les séquences IDENTITY")
    void jeuDemonstrationEtValidationSchema() {
        Exploitation gaec = exploitationRepository.findById("81234567800019").orElseThrow();
        assertThat(gaec.getRaisonSociale()).isEqualTo("GAEC des Trois Chênes");

        Intervention fiche = interventionRepository.findById("A-2026-087").orElseThrow();
        assertThat(fiche.coutPieces()).isEqualByComparingTo("206.00");
        assertThat(fiche.coutMainOeuvre()).isEqualByComparingTo("122.50");
        assertThat(fiche.coutTotal()).isEqualByComparingTo("328.50");

        Facture facture = factureRepository.findById("2026-0214").orElseThrow();
        assertThat(facture.getBons()).hasSize(2);
        assertThat(facture.totalHT()).isEqualByComparingTo("3104.50");
        assertThat(facture.totalTTC()).isEqualByComparingTo("3725.40");
        assertThat(facture.statutAu(LocalDate.of(2026, 10, 1))).isEqualTo(StatutFacture.PAYEE);

        // Vérifie que les séquences auto-incrémentées fonctionnent après les insertions SQL.
        Categorie nouvelleCategorie = categorieRepository.saveAndFlush(
                new Categorie("Épandeur", UniteFacturation.HEURE));
        Personne nouvellePersonne = personneRepository.saveAndFlush(
                new Personne("Dupont", "Claire", gaec));
        assertThat(nouvelleCategorie.getId()).isPositive();
        assertThat(nouvellePersonne.getId()).isPositive();
    }
}

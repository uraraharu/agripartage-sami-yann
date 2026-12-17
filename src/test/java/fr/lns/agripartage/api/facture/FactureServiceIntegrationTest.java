package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.bontravail.BonTravailService;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationService;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.intervention.Intervention;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.OutilAttele;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import fr.lns.agripartage.api.reservation.ReservationService;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Service réel sur H2 : vérifie ce que les mocks ne voient pas (merge de save(), requête des bons à facturer,
 * numérotation lue en base), sur l'exemple des documents (bon 0412, fiche A-2026-087, facture d'août 2026).
 */
@DataJpaTest
@Import({FactureService.class, ExploitationService.class, BonTravailService.class, PersonneService.class,
        ReservationService.class, SalarieService.class})
class FactureServiceIntegrationTest {

    private static final String SIRET_GAEC = "81234567800019";
    private static final String SIRET_EARL = "12345678900011";
    private static final YearMonth AOUT_2026 = YearMonth.of(2026, 8);
    private static final LocalDate EMISSION = LocalDate.of(2026, 9, 5);

    @Autowired
    private FactureService service;

    @Autowired
    private TestEntityManager entityManager;

    private Exploitation gaec;

    @BeforeEach
    void setUp() {
        gaec = entityManager.persist(new Exploitation(SIRET_GAEC, "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
        Exploitation earl = entityManager.persist(new Exploitation(SIRET_EARL, "EARL Mazaud",
                FormeJuridique.EARL, LocalDate.of(2021, 5, 10), 2));
        Personne jean = entityManager.persist(new Personne("Peyrat", "Jean", gaec));
        Personne luc = entityManager.persist(new Personne("Mazaud", "Luc", earl));

        Categorie categorieMoissonneuse = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        categorieMoissonneuse.ajouterTarif(2026, new BigDecimal("138.00"));
        entityManager.persist(categorieMoissonneuse);
        Categorie categorieBroyeur = new Categorie("Broyeur", UniteFacturation.HEURE);
        categorieBroyeur.ajouterTarif(2026, new BigDecimal("46.00"));
        entityManager.persist(categorieBroyeur);
        Automoteur moissonneuse = entityManager.persist(new Automoteur("MOI-01", "Moissonneuse",
                categorieMoissonneuse, luc, 300, new BigDecimal("2314.5")));
        OutilAttele broyeur = entityManager.persist(new OutilAttele("BRO-01", "Broyeur", categorieBroyeur, luc,
                new BigDecimal("2.50"), 90));
        Salarie chauffeur = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        chauffeur.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        entityManager.persist(chauffeur);
        Salarie mecanicien = new Salarie("S03", "Lacour", "Marc", Poste.MECANICIEN_ATELIER);
        mecanicien.ajouterTauxHoraire(2026, new BigDecimal("35.00"));
        entityManager.persist(mecanicien);

        // Bons d'août du GAEC : 0412 (moisson avec chauffeur, puis casse) et 0398 (broyage).
        BonTravail bon0412 = new BonTravail("0412", moissonneuse, jean, LocalDate.of(2026, 8, 14),
                new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));
        bon0412.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
        entityManager.persist(bon0412);
        entityManager.persist(new BonTravail("0398", broyeur, jean, LocalDate.of(2026, 8, 3),
                new BigDecimal("3"), null, null));
        entityManager.persist(new Intervention("A-2026-087", moissonneuse, mecanicien, LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon0412, new BigDecimal("150.00")));
        // Hors de la facture d'août du GAEC : un bon de septembre, et un bon d'août d'une autre exploitation.
        entityManager.persist(new BonTravail("0431", broyeur, jean, LocalDate.of(2026, 9, 1),
                BigDecimal.ONE, null, null));
        entityManager.persist(new BonTravail("0420", broyeur, luc, LocalDate.of(2026, 8, 20),
                new BigDecimal("2"), null, null));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("creer enregistre la facture et son lien avec les bons")
    void creer_puisRelire_bonFacture() {
        service.creer(new FactureDTO("2026-0214", EMISSION, AOUT_2026, SIRET_GAEC, List.of("0398"),
                null, null, null, null, null, null, null, null, null));
        entityManager.flush();
        entityManager.clear();

        Facture relue = service.trouver("2026-0214");

        assertThat(relue.getBons()).extracting(BonTravail::getNumBon).containsExactly("0398");
        assertThat(relue.totalTTC()).isEqualByComparingTo("165.60");
        assertThat(entityManager.find(BonTravail.class, "0398").getFacture().getNumFacture())
                .isEqualTo("2026-0214");
    }

    @Test
    @DisplayName("la facture d'août du GAEC reprend ses bons du mois et la franchise : HT 3 104,50 €, TTC 3 725,40 €")
    void generer_exempleDocuments_bonsDuMoisEtFranchise() {
        service.genererFactureMensuelle(SIRET_GAEC, AOUT_2026, EMISSION);
        entityManager.flush();
        entityManager.clear();

        Facture relue = service.trouver("2026-0001");

        assertThat(relue.getExploitation().getSiret()).isEqualTo(SIRET_GAEC);
        assertThat(relue.getMoisFacture()).isEqualTo(AOUT_2026);
        assertThat(relue.getBons()).extracting(BonTravail::getNumBon).containsExactlyInAnyOrder("0398", "0412");
        assertThat(relue.totalBonsHT()).isEqualByComparingTo("2954.50");
        assertThat(relue.totalFranchises()).isEqualByComparingTo("150.00");
        assertThat(relue.totalHT()).isEqualByComparingTo("3104.50");
        assertThat(relue.totalTTC()).isEqualByComparingTo("3725.40");
        assertThat(entityManager.find(BonTravail.class, "0431").estFacture()).isFalse();
        assertThat(entityManager.find(BonTravail.class, "0420").estFacture()).isFalse();
    }

    @Test
    @DisplayName("les factures suivantes de l'année prennent le numéro suivant ; une nouvelle année repart à 0001 (RG48)")
    void generer_numerotationAnnuelle() {
        entityManager.persist(new Facture("2025-0150", gaec, YearMonth.of(2025, 11), LocalDate.of(2025, 12, 5)));
        entityManager.flush();

        Facture gaecAout = service.genererFactureMensuelle(SIRET_GAEC, AOUT_2026, EMISSION);
        Facture earlAout = service.genererFactureMensuelle(SIRET_EARL, AOUT_2026, EMISSION);
        Facture gaecSeptembre = service.genererFactureMensuelle(SIRET_GAEC, YearMonth.of(2026, 9),
                LocalDate.of(2026, 10, 5));

        assertThat(gaecAout.getNumFacture()).isEqualTo("2026-0001");
        assertThat(earlAout.getNumFacture()).isEqualTo("2026-0002");
        assertThat(earlAout.getBons()).extracting(BonTravail::getNumBon).containsExactly("0420");
        assertThat(gaecSeptembre.getNumFacture()).isEqualTo("2026-0003");
        assertThat(gaecSeptembre.getBons()).extracting(BonTravail::getNumBon).containsExactly("0431");
    }

    @Test
    @DisplayName("générer deux fois le même mois est refusé ; un mois sans bon ne donne pas de facture")
    void generer_deuxFoisOuSansBon_leveException() {
        service.genererFactureMensuelle(SIRET_GAEC, AOUT_2026, EMISSION);
        entityManager.flush();

        assertThatThrownBy(() -> service.genererFactureMensuelle(SIRET_GAEC, AOUT_2026, EMISSION))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("L'exploitation 81234567800019 a déjà une facture pour le mois 2026-08 (RG45)");
        assertThatThrownBy(() -> service.genererFactureMensuelle(SIRET_GAEC, YearMonth.of(2026, 7), EMISSION))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Aucun bon à facturer pour l'exploitation 81234567800019 en 2026-07");
    }
}

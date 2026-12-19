package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.intervention.Intervention;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.OutilAttele;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class FactureRepositoryTest {

    private static final YearMonth AOUT_2026 = YearMonth.of(2026, 8);

    @Autowired
    private FactureRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    private Exploitation gaec;
    private BonTravail bon0412;
    private BonTravail bon0398;

    @BeforeEach
    void setUp() {
        gaec = entityManager.persist(new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
        Personne jean = entityManager.persist(new Personne("Peyrat", "Jean", gaec));
        Categorie categorieMoissonneuse = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        categorieMoissonneuse.ajouterTarif(2026, new BigDecimal("138.00"));
        entityManager.persist(categorieMoissonneuse);
        Categorie categorieBroyeur = new Categorie("Broyeur", UniteFacturation.HEURE);
        categorieBroyeur.ajouterTarif(2026, new BigDecimal("46.00"));
        entityManager.persist(categorieBroyeur);
        Automoteur moissonneuse = entityManager.persist(new Automoteur("MOI-01", "Moissonneuse",
                categorieMoissonneuse, jean, 300, new BigDecimal("2314.5")));
        OutilAttele broyeur = entityManager.persist(new OutilAttele("BRO-01", "Broyeur", categorieBroyeur, jean,
                new BigDecimal("2.50"), 90));
        Salarie chauffeur = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        chauffeur.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        entityManager.persist(chauffeur);
        Salarie mecanicien = new Salarie("S03", "Lacour", "Marc", Poste.MECANICIEN_ATELIER);
        mecanicien.ajouterTauxHoraire(2026, new BigDecimal("35.00"));
        entityManager.persist(mecanicien);

        bon0412 = new BonTravail("0412", moissonneuse, jean, LocalDate.of(2026, 8, 14), new BigDecimal("18.5"),
                new BigDecimal("2314.5"), new BigDecimal("2323.0"));
        bon0412.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
        entityManager.persist(bon0412);
        bon0398 = entityManager.persist(new BonTravail("0398", broyeur, jean, LocalDate.of(2026, 8, 3),
                new BigDecimal("3"), null, null));
        entityManager.persist(new Intervention("A-2026-087", moissonneuse, mecanicien, LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon0412, new BigDecimal("150.00")));
        entityManager.flush();
    }

    @Test
    @DisplayName("une facture relue retrouve ses bons, ses franchises et ses totaux (exemple 2026-0214)")
    void enregistrer_puisRelire_totauxExempleDocumentE() {
        Facture facture = repository.save(new Facture("2026-0214", gaec, AOUT_2026, LocalDate.of(2026, 9, 5)));
        facture.ajouterBon(bon0412);
        facture.ajouterBon(bon0398);
        entityManager.flush();
        entityManager.clear();

        Facture relue = repository.findAvecDetailsByNumFacture("2026-0214").orElseThrow();

        assertThat(relue.getMoisFacture()).isEqualTo(AOUT_2026);
        assertThat(relue.getTauxTva()).isEqualByComparingTo("20.00");
        assertThat(relue.getExploitation().getSiret()).isEqualTo("81234567800019");
        assertThat(relue.getBons()).extracting(BonTravail::getNumBon).containsExactlyInAnyOrder("0412", "0398");
        assertThat(relue.totalFranchises()).isEqualByComparingTo("150.00");
        assertThat(relue.totalHT()).isEqualByComparingTo("3104.50");
        assertThat(relue.totalTTC()).isEqualByComparingTo("3725.40");
        BonTravail bonRelu = entityManager.find(BonTravail.class, "0412");
        assertThat(bonRelu.getFacture().getNumFacture()).isEqualTo("2026-0214");
    }

    @Test
    @DisplayName("le mois est enregistré au format AAAA-MM et sert à contrôler l'unicité exploitation + mois")
    void existsByExploitationEtMois() {
        repository.save(new Facture("2026-0214", gaec, AOUT_2026, LocalDate.of(2026, 9, 5)));
        entityManager.flush();

        Object moisEnBase = entityManager.getEntityManager()
                .createNativeQuery("select mois_facture from facture where num_facture = '2026-0214'")
                .getSingleResult();

        assertThat(String.valueOf(moisEnBase)).isEqualTo("2026-08");
        assertThat(repository.existsByExploitationSiretAndMoisFacture("81234567800019", AOUT_2026)).isTrue();
        assertThat(repository.existsByExploitationSiretAndMoisFacture("81234567800019", YearMonth.of(2026, 9)))
                .isFalse();
    }

    @Test
    @DisplayName("la base refuse une deuxième facture pour la même exploitation et le même mois (RG45)")
    void contrainteUnicite_exploitationEtMois() {
        repository.save(new Facture("2026-0214", gaec, AOUT_2026, LocalDate.of(2026, 9, 5)));
        repository.save(new Facture("2026-0215", gaec, AOUT_2026, LocalDate.of(2026, 9, 6)));

        assertThatThrownBy(() -> entityManager.flush()).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("les factures d'une exploitation sont triées par mois")
    void findByExploitation_trieParMois() {
        repository.save(new Facture("2026-0300", gaec, YearMonth.of(2026, 9), LocalDate.of(2026, 10, 5)));
        repository.save(new Facture("2026-0214", gaec, AOUT_2026, LocalDate.of(2026, 9, 5)));
        entityManager.flush();
        entityManager.clear();

        List<Facture> factures = repository.findByExploitationSiretOrderByMoisFactureAsc("81234567800019");

        assertThat(factures).extracting(Facture::getNumFacture).containsExactly("2026-0214", "2026-0300");
    }
}

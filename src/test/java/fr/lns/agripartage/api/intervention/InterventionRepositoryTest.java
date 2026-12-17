package fr.lns.agripartage.api.intervention;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.bontravail.BonTravailRepository;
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
import fr.lns.agripartage.api.piece.Piece;
import fr.lns.agripartage.api.piece.PieceRepository;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class InterventionRepositoryTest {

    @Autowired
    private InterventionRepository repository;

    @Autowired
    private ExploitationRepository exploitationRepository;

    @Autowired
    private PersonneRepository personneRepository;

    @Autowired
    private CategorieRepository categorieRepository;

    @Autowired
    private MaterielRepository materielRepository;

    @Autowired
    private SalarieRepository salarieRepository;

    @Autowired
    private BonTravailRepository bonTravailRepository;

    @Autowired
    private PieceRepository pieceRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("une réparation après casse est persistée avec son matériel, son salarié et son bon (RG38 à RG41)")
    void persistance_reparationCasse_relueAvecLiens() {
        Exploitation gaec = exploitationRepository.saveAndFlush(new Exploitation(
                "81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC,
                LocalDate.of(2020, 3, 15), 3));
        Personne paul = personneRepository.saveAndFlush(new Personne("Faure", "Paul", gaec));
        Personne jean = personneRepository.saveAndFlush(new Personne("Peyrat", "Jean", gaec));
        Categorie cat = categorieRepository.saveAndFlush(new Categorie("Moissonneuse", UniteFacturation.HECTARE));
        Automoteur moi = materielRepository.saveAndFlush(new Automoteur(
                "MOI-01", "Moissonneuse", cat, paul, 300, new BigDecimal("2314.5")));
        Salarie kevin = new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER);
        kevin.ajouterTauxHoraire(2026, new BigDecimal("28.00"));
        kevin = salarieRepository.saveAndFlush(kevin);
        BonTravail bon = bonTravailRepository.saveAndFlush(new BonTravail(
                "0412", moi, jean, LocalDate.of(2026, 8, 14),
                new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0")));

        Intervention casse = new Intervention(
                "A-2026-087", moi, kevin, LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, new BigDecimal("150.00"));
        casse.setDescription("Remplacement courroie batteur");
        repository.saveAndFlush(casse);
        entityManager.clear();

        Intervention relue = repository.findAvecDetailsByNumFicheAtelier("A-2026-087").orElseThrow();
        assertThat(relue.getMateriel().getNumInventaire()).isEqualTo("MOI-01");
        assertThat(relue.getSalarie().getMatricule()).isEqualTo("S03");
        assertThat(relue.getBonTravail().getNumBon()).isEqualTo("0412");
        assertThat(relue.getMontantFranchise()).isEqualByComparingTo("150.00");
        assertThat(relue.coutMainOeuvre()).isEqualByComparingTo("98.00");

        List<Intervention> parMateriel = repository
                .findByMaterielNumInventaireOrderByDateInterventionAscNumFicheAtelierAsc("MOI-01");
        assertThat(parMateriel).extracting(Intervention::getNumFicheAtelier).containsExactly("A-2026-087");

        List<Intervention> parBon = repository
                .findByBonTravailNumBonOrderByDateInterventionAscNumFicheAtelierAsc("0412");
        assertThat(parBon).extracting(Intervention::getNumFicheAtelier).containsExactly("A-2026-087");
    }

    @Test
    @DisplayName("les pièces utilisées sont persistées avec prix figé, stock baissé et coût d'entretien matériel juste (RG42 à RG44)")
    void persistance_utilisationsPieces_et_coutEntretien() {
        Exploitation gaec = exploitationRepository.saveAndFlush(new Exploitation(
                "81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC,
                LocalDate.of(2020, 3, 15), 3));
        Personne paul = personneRepository.saveAndFlush(new Personne("Faure", "Paul", gaec));
        Categorie cat = categorieRepository.saveAndFlush(new Categorie("Moissonneuse", UniteFacturation.HECTARE));
        Automoteur moi = materielRepository.saveAndFlush(new Automoteur(
                "MOI-01", "Moissonneuse", cat, paul, 300, new BigDecimal("2314.5")));
        Salarie kevin = new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER);
        kevin.ajouterTauxHoraire(2026, new BigDecimal("28.00"));
        kevin = salarieRepository.saveAndFlush(kevin);

        Piece courroie = pieceRepository.saveAndFlush(new Piece("84455012", "Courroie", new BigDecimal("186.40"), 3));
        Piece graisse = pieceRepository.saveAndFlush(new Piece("GR-400", "Cartouche graisse", new BigDecimal("9.80"), 10));

        Intervention fiche = new Intervention("A-2026-087", moi, kevin, LocalDate.of(2026, 8, 16),
                TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));
        fiche.utiliserPiece(courroie, 1);
        fiche.utiliserPiece(graisse, 2);
        repository.saveAndFlush(fiche);

        // Changement du prix catalogue après coup (RG43)
        courroie.setPrixUnitaire(new BigDecimal("220.00"));
        entityManager.flush();
        entityManager.clear();

        Intervention relue = repository.findAvecDetailsByNumFicheAtelier("A-2026-087").orElseThrow();
        assertThat(relue.getUtilisationsPieces()).hasSize(2);
        assertThat(relue.coutPieces()).isEqualByComparingTo("206.00");
        assertThat(relue.coutTotal()).isEqualByComparingTo("304.00");

        Piece courroieRelue = pieceRepository.findById("84455012").orElseThrow();
        assertThat(courroieRelue.getQuantiteStock()).isEqualTo(2);

        Materiel moiRelu = materielRepository.findById("MOI-01").orElseThrow();
        assertThat(moiRelu.coutEntretien(2026)).isEqualByComparingTo("304.00");
    }
}

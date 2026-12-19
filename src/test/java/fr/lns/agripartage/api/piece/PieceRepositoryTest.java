package fr.lns.agripartage.api.piece;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class PieceRepositoryTest {

    @Autowired
    private PieceRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("une pièce est persistée avec sa référence, son prix et son stock et relue fidèlement")
    void persistance_enregistreEtRelit() {
        Piece courroie = new Piece("84455012", "Courroie d'entraînement", new BigDecimal("186.40"), 4);
        repository.saveAndFlush(courroie);
        entityManager.clear();

        Piece relue = repository.findById("84455012").orElseThrow();

        assertThat(relue.getRefFournisseur()).isEqualTo("84455012");
        assertThat(relue.getLibelle()).isEqualTo("Courroie d'entraînement");
        assertThat(relue.getPrixUnitaire()).isEqualByComparingTo("186.40");
        assertThat(relue.getQuantiteStock()).isEqualTo(4);
    }

    @Test
    @DisplayName("le prélèvement de stock persisté est conservé après relecture (RG44)")
    void persistance_preleverStock_conserve() {
        Piece graisse = repository.saveAndFlush(
                new Piece("GR-400", "Cartouche de graisse", new BigDecimal("9.80"), 10));

        graisse.preleverStock(2);
        entityManager.flush();
        entityManager.clear();

        Piece relue = repository.findById("GR-400").orElseThrow();
        assertThat(relue.getQuantiteStock()).isEqualTo(8);
    }
}

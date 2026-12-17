package fr.lns.agripartage.api.salarie;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class SalarieRepositoryTest {

    @Autowired
    private SalarieRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("les taux horaires annuels sont enregistrés et relus avec leur salarié (RG36)")
    void tauxHoraires_enregistresEnCascade() {
        Salarie thomas = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        thomas.ajouterTauxHoraire(2025, new BigDecimal("29.50"));
        thomas.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        repository.saveAndFlush(thomas);
        entityManager.clear();

        Salarie relu = repository.findById("S02").orElseThrow();

        assertThat(relu.getTauxHoraires()).extracting(TauxHoraire::getAnnee).containsExactly(2025, 2026);
        assertThat(relu.tauxPour(2025).getTauxHoraire()).isEqualByComparingTo("29.50");
        assertThat(relu.tauxPour(2026).getSalarie()).isEqualTo(relu);
    }
}

package fr.lns.agripartage.api.categorie;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CategorieRepositoryTest {

    @Autowired
    private CategorieRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("existsByLibelle détecte un libellé déjà enregistré")
    void existsByLibelle() {
        repository.save(new Categorie("Tracteur", UniteFacturation.HEURE));

        assertThat(repository.existsByLibelle("Tracteur")).isTrue();
        assertThat(repository.existsByLibelle("Moissonneuse")).isFalse();
    }

    @Test
    @DisplayName("existsByLibelleAndIdNot ignore la catégorie elle-même")
    void existsByLibelleAndIdNot() {
        Categorie tracteur = repository.save(new Categorie("Tracteur", UniteFacturation.HEURE));
        Categorie semoir = repository.save(new Categorie("Semoir", UniteFacturation.HECTARE));

        assertThat(repository.existsByLibelleAndIdNot("Tracteur", tracteur.getId())).isFalse();
        assertThat(repository.existsByLibelleAndIdNot("Tracteur", semoir.getId())).isTrue();
    }

    @Test
    @DisplayName("les tarifs annuels sont enregistrés et relus avec leur catégorie (RG19)")
    void tarifs_enregistresEnCascade() {
        Categorie moissonneuse = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        moissonneuse.ajouterTarif(2025, new BigDecimal("132.00"));
        moissonneuse.ajouterTarif(2026, new BigDecimal("138.00"));
        Integer id = repository.saveAndFlush(moissonneuse).getId();
        entityManager.clear();

        Categorie relue = repository.findById(id).orElseThrow();

        assertThat(relue.getTarifs()).extracting(Tarif::getAnnee).containsExactly(2025, 2026);
        assertThat(relue.tarifPour(2025).getPrixUnitaire()).isEqualByComparingTo("132.00");
        assertThat(relue.tarifPour(2026).getCategorie()).isEqualTo(relue);
    }
}

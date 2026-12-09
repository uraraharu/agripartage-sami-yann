package fr.lns.agripartage.categorie;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CategorieRepositoryTest {

    @Autowired
    private CategorieRepository repository;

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
}

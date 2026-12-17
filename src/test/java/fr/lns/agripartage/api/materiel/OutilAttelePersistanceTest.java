package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.personne.Personne;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie le mapping JPA de l'outil attelé et la cohabitation des deux familles (héritage JOINED). */
@DataJpaTest
class OutilAttelePersistanceTest {

    @Autowired
    private TestEntityManager entityManager;

    private Categorie categorie;
    private Personne responsable;

    @BeforeEach
    void setUp() {
        Exploitation gaec = entityManager.persist(new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2010, 1, 15), 10));
        categorie = entityManager.persist(new Categorie("Charrue 4 corps", UniteFacturation.HECTARE));
        responsable = entityManager.persist(new Personne("Peyrat", "Jean", gaec));
    }

    @Test
    @DisplayName("un outil attelé enregistré est relu comme matériel, avec ses données propres (RG9, RG11)")
    void persister_puisRelireCommeMateriel() {
        entityManager.persistAndFlush(new OutilAttele("CHA-01", "Charrue", categorie, responsable,
                new BigDecimal("1.60"), 110));
        entityManager.clear();

        Materiel relu = entityManager.find(Materiel.class, "CHA-01");

        assertThat(relu).isInstanceOf(OutilAttele.class);
        OutilAttele outil = (OutilAttele) relu;
        assertThat(outil.getLargeurTravailM()).isEqualByComparingTo("1.60");
        assertThat(outil.getPuissanceMinCh()).isEqualTo(110);
    }

    @Test
    @DisplayName("automoteurs et outils attelés cohabitent ; la colonne type_materiel indique la famille")
    void persister_deuxFamilles_typeMaterielRenseigne() {
        entityManager.persist(new Automoteur("TRA-01", "Tracteur", categorie, responsable,
                130, new BigDecimal("1200.0")));
        entityManager.persist(new OutilAttele("CHA-01", "Charrue", categorie, responsable,
                new BigDecimal("1.60"), 110));
        entityManager.flush();
        entityManager.clear();

        List<Materiel> materiels = entityManager.getEntityManager()
                .createQuery("select m from Materiel m order by m.numInventaire", Materiel.class)
                .getResultList();
        List<?> lignes = entityManager.getEntityManager()
                .createNativeQuery("select type_materiel from materiel order by num_inventaire")
                .getResultList();
        List<String> types = lignes.stream().map(String::valueOf).toList();

        assertThat(materiels).hasExactlyElementsOfTypes(OutilAttele.class, Automoteur.class);
        assertThat(types).containsExactly("OUTIL_ATTELE", "AUTOMOTEUR");
    }
}

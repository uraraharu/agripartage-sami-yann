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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Vérifie le mapping JPA de l'automoteur (héritage JOINED) sur la base H2 de test. */
@DataJpaTest
class AutomoteurPersistanceTest {

    @Autowired
    private TestEntityManager entityManager;

    private Categorie categorie;
    private Personne responsable;

    @BeforeEach
    void setUp() {
        Exploitation gaec = entityManager.persist(new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2010, 1, 15), 10));
        categorie = entityManager.persist(new Categorie("Moissonneuse-batteuse", UniteFacturation.HECTARE));
        responsable = entityManager.persist(new Personne("Peyrat", "Jean", gaec));
    }

    private Automoteur automoteur(String numInventaire) {
        return new Automoteur(numInventaire, "Moissonneuse", categorie, responsable, 300, new BigDecimal("2323.0"));
    }

    @Test
    @DisplayName("un automoteur enregistré est relu comme matériel, avec ses données propres (RG9)")
    void persister_puisRelireCommeMateriel() {
        Automoteur moissonneuse = automoteur("MOI-01");
        moissonneuse.setImmatriculation("AB-123-CD");
        entityManager.persistAndFlush(moissonneuse);
        entityManager.clear();

        Materiel relu = entityManager.find(Materiel.class, "MOI-01");

        assertThat(relu).isInstanceOf(Automoteur.class);
        Automoteur automoteur = (Automoteur) relu;
        assertThat(automoteur.getPuissanceCh()).isEqualTo(300);
        assertThat(automoteur.getCompteurHoraire()).isEqualByComparingTo("2323.0");
        assertThat(automoteur.getImmatriculation()).isEqualTo("AB-123-CD");
        assertThat(automoteur.getCategorie().getLibelle()).isEqualTo("Moissonneuse-batteuse");
        assertThat(automoteur.estResponsable(entityManager.find(Personne.class, responsable.getId()))).isTrue();
    }

    @Test
    @DisplayName("deux automoteurs sans immatriculation sont acceptés")
    void persister_deuxSansImmatriculation_acceptes() {
        entityManager.persist(automoteur("TRA-01"));
        entityManager.persist(automoteur("TRA-02"));
        entityManager.flush();

        assertThat(entityManager.find(Automoteur.class, "TRA-02")).isNotNull();
    }

    @Test
    @DisplayName("une immatriculation déjà utilisée est refusée par la base (RG10)")
    void persister_immatriculationEnDouble_refusee() {
        Automoteur premier = automoteur("TRA-01");
        premier.setImmatriculation("AB-123-CD");
        entityManager.persistAndFlush(premier);

        Automoteur second = automoteur("TRA-02");
        second.setImmatriculation("ab-123-cd");

        assertThatThrownBy(() -> entityManager.persistAndFlush(second))
                .isInstanceOf(org.hibernate.exception.ConstraintViolationException.class);
    }
}

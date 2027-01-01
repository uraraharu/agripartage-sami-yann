package fr.lns.agripartage.api.compte;

import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Comptes sur le schéma créé par les migrations Flyway ({@code V3__compte.sql}). */
@DataJpaTest
class CompteRepositoryTest {

    @Autowired
    private CompteRepository repository;
    @Autowired
    private TestEntityManager entites;
    @Autowired
    private JdbcTemplate sql;

    private Integer idAnne;

    @BeforeEach
    void preparer() {
        Exploitation gaec = entites.persist(new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
        Personne anne = entites.persist(new Personne("Durand", "Anne", gaec));
        Salarie paul = entites.persist(new Salarie("S01", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN));
        entites.persist(new Compte("anne", CompteTest.EMPREINTE, anne));
        entites.persist(new Compte("paul", CompteTest.EMPREINTE, paul));
        entites.flush();
        entites.clear();
        idAnne = anne.getId();
    }

    @Test
    @DisplayName("le titulaire est lisible hors transaction : il est chargé avec le compte")
    void trouver_titulaireCharge() {
        Compte compte = repository.findByIdentifiant("paul").orElseThrow();
        entites.clear();

        assertThat(CompteDTO.depuis(compte).matriculeSalarie()).isEqualTo("S01");
        assertThat(repository.findAllByOrderByIdentifiant()).extracting(Compte::getIdentifiant)
                .containsExactly("anne", "paul");
    }

    @Test
    @DisplayName("recherches d'unicité")
    void existence() {
        assertThat(repository.existsByIdentifiant("anne")).isTrue();
        assertThat(repository.existsByPersonneId(idAnne)).isTrue();
        assertThat(repository.existsBySalarieMatricule("S01")).isTrue();
        assertThat(repository.existsBySalarieMatricule("S99")).isFalse();
    }

    @Test
    @DisplayName("la base refuse un identifiant en double")
    void identifiantDouble_refuse() {
        assertThatThrownBy(() -> repository.saveAndFlush(Compte.administration("paul", CompteTest.EMPREINTE)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("la base refuse deux titulaires pour un même compte")
    void deuxTitulaires_refuse() {
        sql.update("DELETE FROM compte WHERE identifiant = 'paul'");
        assertThatThrownBy(() -> sql.update("UPDATE compte SET matricule = 'S01' WHERE identifiant = 'anne'"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}

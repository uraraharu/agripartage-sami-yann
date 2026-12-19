package fr.lns.agripartage.api.personne;

import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationRepository;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class PersonneRepositoryTest {

    @Autowired
    private PersonneRepository personneRepository;

    @Autowired
    private ExploitationRepository exploitationRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Exploitation gaec;
    private Exploitation earl;

    @BeforeEach
    void setUp() {
        gaec = exploitationRepository.save(new Exploitation(
                "81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
        earl = exploitationRepository.save(new Exploitation(
                "12345678900011", "EARL du Moulin", FormeJuridique.EARL, LocalDate.of(2021, 5, 10), 2));
    }

    @Test
    @DisplayName("existsByEmailIgnoreCase détecte un email déjà enregistré quelle que soit la casse")
    void existsByEmailIgnoreCase() {
        Personne jean = new Personne("Peyrat", "Jean", gaec);
        jean.setEmail("Jean.Peyrat@gaec.fr");
        personneRepository.save(jean);

        assertThat(personneRepository.existsByEmailIgnoreCase("jean.peyrat@gaec.fr")).isTrue();
        assertThat(personneRepository.existsByEmailIgnoreCase("autre@gaec.fr")).isFalse();
    }

    @Test
    @DisplayName("existsByEmailIgnoreCaseAndIdNot ignore la personne elle-même")
    void existsByEmailIgnoreCaseAndIdNot() {
        Personne jean = new Personne("Peyrat", "Jean", gaec);
        jean.setEmail("jean@gaec.fr");
        jean = personneRepository.save(jean);

        Personne alain = new Personne("Peyrat", "Alain", gaec);
        alain.setEmail("alain@gaec.fr");
        alain = personneRepository.save(alain);

        assertThat(personneRepository.existsByEmailIgnoreCaseAndIdNot("JEAN@GAEC.FR", jean.getId())).isFalse();
        assertThat(personneRepository.existsByEmailIgnoreCaseAndIdNot("JEAN@GAEC.FR", alain.getId())).isTrue();
    }

    @Test
    @DisplayName("le contrôle du représentant distingue chaque exploitation et ignore la personne modifiée (RG5)")
    void existsByExploitationSiretAndEstRepresentantTrue() {
        Personne jean = new Personne("Peyrat", "Jean", gaec);
        jean.setEstRepresentant(true);
        jean = personneRepository.save(jean);

        Personne alain = new Personne("Peyrat", "Alain", gaec);
        alain = personneRepository.save(alain);

        assertThat(personneRepository.existsByExploitationSiretAndEstRepresentantTrue(gaec.getSiret())).isTrue();
        assertThat(personneRepository.existsByExploitationSiretAndEstRepresentantTrue(earl.getSiret())).isFalse();
        assertThat(personneRepository.existsByExploitationSiretAndEstRepresentantTrueAndIdNot(
                gaec.getSiret(), jean.getId())).isFalse();
        assertThat(personneRepository.existsByExploitationSiretAndEstRepresentantTrueAndIdNot(
                gaec.getSiret(), alain.getId())).isTrue();
    }

    @Test
    @DisplayName("findByExploitationSiretOrderByNomAscPrenomAsc trie les membres d'une exploitation")
    void findByExploitationSiretOrderByNomAscPrenomAsc() {
        personneRepository.save(new Personne("Peyrat", "Jean", gaec));
        personneRepository.save(new Personne("Peyrat", "Alain", gaec));
        personneRepository.save(new Personne("Martin", "Luc", earl));

        assertThat(personneRepository.findByExploitationSiretOrderByNomAscPrenomAsc(gaec.getSiret()))
                .extracting(Personne::getPrenom)
                .containsExactly("Alain", "Jean");
    }

    @Test
    @DisplayName("la relation bidirectionnelle Exploitation <-> Personne est rechargée depuis la base")
    void exploitation_membresEtRepresentant_persistes() {
        Personne jean = new Personne("Peyrat", "Jean", gaec);
        Personne alain = new Personne("Peyrat", "Alain", gaec);
        gaec.designerRepresentant(jean);
        personneRepository.save(jean);
        personneRepository.save(alain);

        entityManager.flush();
        entityManager.clear();

        Exploitation rechargee = exploitationRepository.findById(gaec.getSiret()).orElseThrow();
        assertThat(rechargee.getMembres()).extracting(Personne::getPrenom).containsExactlyInAnyOrder("Jean", "Alain");
        assertThat(rechargee.getRepresentant().getPrenom()).isEqualTo("Jean");
    }
}

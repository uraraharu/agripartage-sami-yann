package fr.lns.agripartage.api.personne;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationService;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonneServiceTest {

    private static final Integer ID = 1;
    private static final String SIRET = "81234567800019";

    @Mock
    private PersonneRepository repository;

    @Mock
    private ExploitationService exploitationService;

    @InjectMocks
    private PersonneService service;

    private static Exploitation gaec() {
        return new Exploitation(SIRET, "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
    }

    private static Personne jean() {
        Personne personne = new Personne("Peyrat", "Jean", gaec());
        personne.setTelPortable("0612345678");
        personne.setEmail("jean.peyrat@gaec.fr");
        personne.setEstRepresentant(true);
        return personne;
    }

    @Test
    @DisplayName("lister trie les personnes par nom puis prénom")
    void lister_trieParNomPrenom() {
        List<Personne> personnes = List.of(jean());
        when(repository.findAll(Sort.by("nom", "prenom"))).thenReturn(personnes);

        assertThat(service.lister()).isSameAs(personnes);
    }

    @Test
    @DisplayName("listerParExploitation vérifie l'exploitation et renvoie ses membres")
    void listerParExploitation_renvoieMembres() {
        List<Personne> personnes = List.of(jean());
        when(exploitationService.trouver(SIRET)).thenReturn(gaec());
        when(repository.findByExploitationSiretOrderByNomAscPrenomAsc(SIRET)).thenReturn(personnes);

        assertThat(service.listerParExploitation(SIRET)).isSameAs(personnes);
    }

    @Test
    @DisplayName("trouver lève une exception si l'identifiant est inconnu")
    void trouver_idInconnu_leveException() {
        when(repository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(ID))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Aucune personne avec l'identifiant 1");
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("une personne valide est enregistrée avec ses champs optionnels et son statut")
        void creer_donneesValides_enregistre() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec());
            when(repository.existsByEmailIgnoreCase("jean@gaec.fr")).thenReturn(false);
            when(repository.existsByExploitationSiretAndEstRepresentantTrue(SIRET)).thenReturn(false);
            when(repository.save(any(Personne.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Personne creee = service.creer(new PersonneDTO(
                    99, "  Peyrat ", " Jean ", "0612345678", "jean@gaec.fr", true, SIRET));

            assertThat(creee.getId()).isNull();
            assertThat(creee.getNom()).isEqualTo("Peyrat");
            assertThat(creee.getPrenom()).isEqualTo("Jean");
            assertThat(creee.getTelPortable()).isEqualTo("0612345678");
            assertThat(creee.getEmail()).isEqualTo("jean@gaec.fr");
            assertThat(creee.isEstRepresentant()).isTrue();
            assertThat(creee.getExploitation().getSiret()).isEqualTo(SIRET);
        }

        @Test
        @DisplayName("une personne sans email ni téléphone ni statut représentant est enregistrée")
        void creer_champsOptionnelsAbsents_enregistre() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec());
            when(repository.save(any(Personne.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Personne creee = service.creer(new PersonneDTO(null, "Peyrat", "Alain", null, null, false, SIRET));

            assertThat(creee.getEmail()).isNull();
            assertThat(creee.isEstRepresentant()).isFalse();
            verify(repository, never()).existsByEmailIgnoreCase(any());
            verify(repository, never()).existsByExploitationSiretAndEstRepresentantTrue(any());
        }

        @Test
        @DisplayName("un SIRET d'exploitation absent est refusé")
        void creer_siretAbsent_leveException() {
            assertThatThrownBy(() -> service.creer(
                    new PersonneDTO(null, "Peyrat", "Jean", null, null, false, "  ")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le SIRET de l'exploitation est obligatoire");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("un email déjà utilisé est refusé")
        void creer_emailExistant_leveException() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec());
            when(repository.existsByEmailIgnoreCase("jean@gaec.fr")).thenReturn(true);

            assertThatThrownBy(() -> service.creer(
                    new PersonneDTO(null, "Peyrat", "Jean", null, "jean@gaec.fr", false, SIRET)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une personne avec l'adresse mail « jean@gaec.fr » existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("un deuxième représentant pour la même exploitation est refusé (RG5)")
        void creer_secondRepresentant_leveException() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec());
            when(repository.existsByExploitationSiretAndEstRepresentantTrue(SIRET)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(
                    new PersonneDTO(null, "Peyrat", "Alain", null, null, true, SIRET)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'exploitation " + SIRET + " a déjà un représentant (RG5)");
            verify(repository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Modification et suppression")
    class ModificationSuppression {

        @Test
        @DisplayName("modifier met à jour les informations de la personne")
        void modifier_donneesValides_metAJour() {
            when(repository.findById(ID)).thenReturn(Optional.of(jean()));
            when(exploitationService.trouver(SIRET)).thenReturn(gaec());
            when(repository.existsByEmailIgnoreCaseAndIdNot("alain@gaec.fr", ID)).thenReturn(false);

            Personne modifiee = service.modifier(ID, new PersonneDTO(
                    ID, "Peyrat", "Alain", "0699887766", "alain@gaec.fr", false, SIRET));

            assertThat(modifiee.getPrenom()).isEqualTo("Alain");
            assertThat(modifiee.getTelPortable()).isEqualTo("0699887766");
            assertThat(modifiee.getEmail()).isEqualTo("alain@gaec.fr");
            assertThat(modifiee.isEstRepresentant()).isFalse();
        }

        @Test
        @DisplayName("modifier avec l'email d'une autre personne est refusé")
        void modifier_emailUtilise_leveException() {
            when(repository.findById(ID)).thenReturn(Optional.of(jean()));
            when(exploitationService.trouver(SIRET)).thenReturn(gaec());
            when(repository.existsByEmailIgnoreCaseAndIdNot("autre@gaec.fr", ID)).thenReturn(true);

            assertThatThrownBy(() -> service.modifier(ID, new PersonneDTO(
                    null, "Peyrat", "Jean", null, "autre@gaec.fr", false, SIRET)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une personne avec l'adresse mail « autre@gaec.fr » existe déjà");
        }

        @Test
        @DisplayName("modifier pour devenir représentant alors qu'un autre l'est déjà est refusé (RG5)")
        void modifier_secondRepresentant_leveException() {
            when(repository.findById(ID)).thenReturn(Optional.of(jean()));
            when(exploitationService.trouver(SIRET)).thenReturn(gaec());
            when(repository.existsByExploitationSiretAndEstRepresentantTrueAndIdNot(SIRET, ID)).thenReturn(true);

            assertThatThrownBy(() -> service.modifier(ID, new PersonneDTO(
                    null, "Peyrat", "Jean", null, null, true, SIRET)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'exploitation " + SIRET + " a déjà un représentant (RG5)");
        }

        @Test
        @DisplayName("modifier avec un identifiant du corps différent de l'URL est refusé")
        void modifier_identifiantIncoherent_leveException() {
            assertThatThrownBy(() -> service.modifier(ID, new PersonneDTO(
                    2, "Peyrat", "Jean", null, null, false, SIRET)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'identifiant du corps (2) ne correspond pas à celui de l'URL (1)");
            verify(repository, never()).findById(any());
        }

        @Test
        @DisplayName("designerRepresentant remplace l'ancien représentant de l'exploitation (RG5)")
        void designerRepresentant_changeRepresentant() {
            Exploitation gaec = gaec();
            Personne jean = new Personne("Peyrat", "Jean", gaec);
            jean.setEstRepresentant(true);
            Personne alain = new Personne("Peyrat", "Alain", gaec);
            when(repository.findById(2)).thenReturn(Optional.of(alain));

            Personne resultat = service.designerRepresentant(2);

            assertThat(resultat.isEstRepresentant()).isTrue();
            assertThat(jean.isEstRepresentant()).isFalse();
            assertThat(gaec.getRepresentant()).isEqualTo(alain);
        }

        @Test
        @DisplayName("supprimer supprime la personne trouvée")
        void supprimer_idExistant_supprime() {
            Personne personne = jean();
            when(repository.findById(ID)).thenReturn(Optional.of(personne));

            service.supprimer(ID);

            verify(repository).delete(personne);
        }

        @Test
        @DisplayName("supprimer un identifiant inconnu lève une exception")
        void supprimer_idInconnu_leveException() {
            when(repository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.supprimer(ID)).isInstanceOf(RessourceIntrouvableException.class);
            verify(repository, never()).delete(any());
        }
    }
}

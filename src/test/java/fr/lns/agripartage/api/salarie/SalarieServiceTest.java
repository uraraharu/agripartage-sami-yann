package fr.lns.agripartage.api.salarie;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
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
class SalarieServiceTest {

    private static final String MATRICULE = "S01";
    private static final LocalDate DATE_EMBAUCHE = LocalDate.of(2018, 9, 1);

    @Mock
    private SalarieRepository repository;

    @InjectMocks
    private SalarieService service;

    private static Salarie salarie() {
        return new Salarie(MATRICULE, "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN);
    }

    @Test
    @DisplayName("lister trie les salariés par nom puis prénom")
    void lister_trieParNomPrenom() {
        List<Salarie> salaries = List.of(salarie());
        when(repository.findAll(Sort.by("nom", "prenom"))).thenReturn(salaries);

        assertThat(service.lister()).isSameAs(salaries);
    }

    @Test
    @DisplayName("trouver lève une exception si le matricule est inconnu")
    void trouver_matriculeInconnu_leveException() {
        when(repository.findById(MATRICULE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(MATRICULE))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Aucun salarié avec le matricule S01");
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("un salarié nouveau est enregistré avec sa date d'embauche")
        void creer_matriculeLibre_enregistre() {
            when(repository.existsById(MATRICULE)).thenReturn(false);
            when(repository.save(any(Salarie.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Salarie cree = service.creer(
                    new SalarieDTO(MATRICULE, "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN, DATE_EMBAUCHE, false));

            assertThat(cree.getMatricule()).isEqualTo(MATRICULE);
            assertThat(cree.getDateEmbauche()).isEqualTo(DATE_EMBAUCHE);
        }

        @Test
        @DisplayName("un matricule déjà utilisé est refusé (RG36)")
        void creer_matriculeExistant_leveException() {
            when(repository.existsById(MATRICULE)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(
                    new SalarieDTO(MATRICULE, "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN, null, false)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Un salarié avec le matricule S01 existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("un matricule mal formé est refusé par l'entité")
        void creer_matriculeInvalide_leveException() {
            assertThatThrownBy(() -> service.creer(
                    new SalarieDTO("X1", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN, null, false)))
                    .isInstanceOf(IllegalArgumentException.class);
            verify(repository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Modification et suppression")
    class ModificationSuppression {

        @Test
        @DisplayName("modifier met à jour nom, prénom, poste et date d'embauche")
        void modifier_donneesValides_metAJour() {
            when(repository.findById(MATRICULE)).thenReturn(Optional.of(salarie()));

            Salarie modifie = service.modifier(MATRICULE,
                    new SalarieDTO(null, "Durand", "Léa", Poste.MECANICIEN_ATELIER, DATE_EMBAUCHE, false));

            assertThat(modifie.getNom()).isEqualTo("Durand");
            assertThat(modifie.getPrenom()).isEqualTo("Léa");
            assertThat(modifie.getPoste()).isEqualTo(Poste.MECANICIEN_ATELIER);
            assertThat(modifie.getDateEmbauche()).isEqualTo(DATE_EMBAUCHE);
            assertThat(modifie.peutConduire()).isFalse();
        }

        @Test
        @DisplayName("modifier avec un poste absent est refusé")
        void modifier_posteAbsent_leveException() {
            when(repository.findById(MATRICULE)).thenReturn(Optional.of(salarie()));

            assertThatThrownBy(() -> service.modifier(MATRICULE, new SalarieDTO(null, "Durand", "Léa", null, null, false)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le poste du salarié est obligatoire");
        }

        @Test
        @DisplayName("modifier ignore peutConduire du DTO : il est calculé à partir du poste (RG37)")
        void modifier_peutConduireFourni_ignore() {
            when(repository.findById(MATRICULE)).thenReturn(Optional.of(salarie()));

            Salarie modifie = service.modifier(MATRICULE,
                    new SalarieDTO(MATRICULE, "Martin", "Paul", Poste.MECANICIEN_ATELIER, null, true));

            assertThat(modifie.peutConduire()).isFalse();
        }

        @Test
        @DisplayName("modifier avec un matricule du corps différent de l'URL est refusé (RG36)")
        void modifier_matriculeIncoherent_leveException() {
            assertThatThrownBy(() -> service.modifier(MATRICULE,
                    new SalarieDTO("S02", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN, null, true)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le matricule du corps (S02) ne correspond pas à celui de l'URL (S01)");
            verify(repository, never()).findById(any());
        }

        @Test
        @DisplayName("supprimer supprime le salarié trouvé")
        void supprimer_matriculeExistant_supprime() {
            Salarie salarie = salarie();
            when(repository.findById(MATRICULE)).thenReturn(Optional.of(salarie));

            service.supprimer(MATRICULE);

            verify(repository).delete(salarie);
        }
    }

    @Nested
    @DisplayName("Taux horaires (RG36)")
    class TauxHoraires {

        @Test
        @DisplayName("ajouterTauxHoraire enregistre un nouveau taux pour le salarié")
        void ajouterTauxHoraire_valide_ajoute() {
            Salarie salarie = salarie();
            when(repository.findById(MATRICULE)).thenReturn(Optional.of(salarie));

            TauxHoraire taux = service.ajouterTauxHoraire(
                    MATRICULE, new TauxHoraireDTO(2026, new BigDecimal("31.00")));

            assertThat(taux.getAnnee()).isEqualTo(2026);
            assertThat(taux.getTauxHoraire()).isEqualByComparingTo("31.00");
        }

        @Test
        @DisplayName("ajouterTauxHoraire refuse une année nulle")
        void ajouterTauxHoraire_anneeNulle_leveException() {
            assertThatThrownBy(() -> service.ajouterTauxHoraire(
                    MATRICULE, new TauxHoraireDTO(null, new BigDecimal("31.00"))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'année du taux horaire est obligatoire");
        }

        @Test
        @DisplayName("modifierTauxHoraire met à jour le taux existant et refuse une année incohérente")
        void modifierTauxHoraire_valideEtIncoherent() {
            Salarie salarie = salarie();
            salarie.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
            when(repository.findById(MATRICULE)).thenReturn(Optional.of(salarie));

            TauxHoraire modifie = service.modifierTauxHoraire(
                    MATRICULE, 2026, new TauxHoraireDTO(2026, new BigDecimal("32.50")));
            assertThat(modifie.getTauxHoraire()).isEqualByComparingTo("32.50");

            assertThatThrownBy(() -> service.modifierTauxHoraire(
                    MATRICULE, 2026, new TauxHoraireDTO(2025, new BigDecimal("33.00"))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'année du corps (2025) ne correspond pas à celui de l'URL (2026)");
        }

        @Test
        @DisplayName("trouverTauxHoraire lève une exception si l'année n'existe pas")
        void trouverTauxHoraire_anneeAbsente_leveException() {
            when(repository.findById(MATRICULE)).thenReturn(Optional.of(salarie()));

            assertThatThrownBy(() -> service.trouverTauxHoraire(MATRICULE, 2027))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucun taux horaire pour le salarié « S01 » en 2027");
        }
    }
}

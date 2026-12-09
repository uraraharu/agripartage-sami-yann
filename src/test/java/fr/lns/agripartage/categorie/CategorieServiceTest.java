package fr.lns.agripartage.categorie;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategorieServiceTest {

    private static final Integer ID = 1;

    @Mock
    private CategorieRepository repository;

    @InjectMocks
    private CategorieService service;

    private static Categorie tracteur() {
        return new Categorie("Tracteur", UniteFacturation.HEURE);
    }

    @Test
    @DisplayName("lister trie les catégories par libellé")
    void lister_trieParLibelle() {
        List<Categorie> categories = List.of(tracteur());
        when(repository.findAll(Sort.by("libelle"))).thenReturn(categories);

        assertThat(service.lister()).isSameAs(categories);
    }

    @Test
    @DisplayName("trouver lève une exception si l'identifiant est inconnu")
    void trouver_idInconnu_leveException() {
        when(repository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(ID))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Aucune catégorie avec l'identifiant 1");
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("un libellé libre est enregistré, nettoyé de ses espaces")
        void creer_libelleLibre_enregistre() {
            when(repository.existsByLibelle("Tracteur")).thenReturn(false);
            when(repository.save(any(Categorie.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Categorie creee = service.creer(new CategorieCreation("  Tracteur ", UniteFacturation.HEURE));

            assertThat(creee.getLibelle()).isEqualTo("Tracteur");
            assertThat(creee.getUniteFacturation()).isEqualTo(UniteFacturation.HEURE);
        }

        @Test
        @DisplayName("un libellé déjà utilisé est refusé")
        void creer_libelleExistant_leveException() {
            when(repository.existsByLibelle("Tracteur")).thenReturn(true);

            assertThatThrownBy(() -> service.creer(new CategorieCreation("Tracteur", UniteFacturation.HEURE)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une catégorie nommée « Tracteur » existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("une unité de facturation absente est refusée par l'entité")
        void creer_uniteAbsente_leveException() {
            assertThatThrownBy(() -> service.creer(new CategorieCreation("Tracteur", null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'unité de facturation est obligatoire");
            verify(repository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Modification et suppression")
    class ModificationSuppression {

        @Test
        @DisplayName("modifier change le libellé s'il n'est pas utilisé par une autre catégorie")
        void modifier_libelleLibre_metAJour() {
            when(repository.findById(ID)).thenReturn(Optional.of(tracteur()));
            when(repository.existsByLibelleAndIdNot("Tracteur vigneron", ID)).thenReturn(false);

            Categorie modifiee = service.modifier(ID, new CategorieModification("Tracteur vigneron"));

            assertThat(modifiee.getLibelle()).isEqualTo("Tracteur vigneron");
            assertThat(modifiee.getUniteFacturation()).isEqualTo(UniteFacturation.HEURE);
        }

        @Test
        @DisplayName("modifier vers le libellé d'une autre catégorie est refusé")
        void modifier_libelleUtilise_leveException() {
            when(repository.findById(ID)).thenReturn(Optional.of(tracteur()));
            when(repository.existsByLibelleAndIdNot("Semoir", ID)).thenReturn(true);

            assertThatThrownBy(() -> service.modifier(ID, new CategorieModification("Semoir")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une catégorie nommée « Semoir » existe déjà");
        }

        @Test
        @DisplayName("supprimer supprime la catégorie trouvée")
        void supprimer_idExistant_supprime() {
            Categorie categorie = tracteur();
            when(repository.findById(ID)).thenReturn(Optional.of(categorie));

            service.supprimer(ID);

            verify(repository).delete(categorie);
        }
    }
}

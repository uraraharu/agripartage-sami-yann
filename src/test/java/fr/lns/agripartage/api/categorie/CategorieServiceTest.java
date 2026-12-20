package fr.lns.agripartage.api.categorie;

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

            Categorie creee = service.creer(new CategorieDTO(null, "  Tracteur ", UniteFacturation.HEURE));

            assertThat(creee.getLibelle()).isEqualTo("Tracteur");
            assertThat(creee.getUniteFacturation()).isEqualTo(UniteFacturation.HEURE);
        }

        @Test
        @DisplayName("l'identifiant fourni dans le DTO est ignoré : il est généré par la base")
        void creer_identifiantFourni_ignore() {
            when(repository.existsByLibelle("Tracteur")).thenReturn(false);
            when(repository.save(any(Categorie.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Categorie creee = service.creer(new CategorieDTO(42, "Tracteur", UniteFacturation.HEURE));

            assertThat(creee.getId()).isNull();
        }

        @Test
        @DisplayName("un libellé déjà utilisé est refusé")
        void creer_libelleExistant_leveException() {
            when(repository.existsByLibelle("Tracteur")).thenReturn(true);

            assertThatThrownBy(() -> service.creer(new CategorieDTO(null, "Tracteur", UniteFacturation.HEURE)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une catégorie nommée « Tracteur » existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("une unité de facturation absente est refusée par l'entité")
        void creer_uniteAbsente_leveException() {
            assertThatThrownBy(() -> service.creer(new CategorieDTO(null, "Tracteur", null)))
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

            Categorie modifiee = service.modifier(ID, new CategorieDTO(null, "Tracteur vigneron", null));

            assertThat(modifiee.getLibelle()).isEqualTo("Tracteur vigneron");
            assertThat(modifiee.getUniteFacturation()).isEqualTo(UniteFacturation.HEURE);
        }

        @Test
        @DisplayName("modifier vers le libellé d'une autre catégorie est refusé")
        void modifier_libelleUtilise_leveException() {
            when(repository.findById(ID)).thenReturn(Optional.of(tracteur()));
            when(repository.existsByLibelleAndIdNot("Semoir", ID)).thenReturn(true);

            assertThatThrownBy(() -> service.modifier(ID, new CategorieDTO(null, "Semoir", null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une catégorie nommée « Semoir » existe déjà");
        }

        @Test
        @DisplayName("modifier en renvoyant la même unité de facturation est accepté")
        void modifier_uniteIdentique_accepte() {
            when(repository.findById(ID)).thenReturn(Optional.of(tracteur()));
            when(repository.existsByLibelleAndIdNot("Tracteur vigneron", ID)).thenReturn(false);

            Categorie modifiee = service.modifier(ID, new CategorieDTO(ID, "Tracteur vigneron", UniteFacturation.HEURE));

            assertThat(modifiee.getLibelle()).isEqualTo("Tracteur vigneron");
        }

        @Test
        @DisplayName("modifier l'unité de facturation est refusé (RG17)")
        void modifier_uniteDifferente_leveException() {
            Categorie categorie = tracteur();
            when(repository.findById(ID)).thenReturn(Optional.of(categorie));

            assertThatThrownBy(() -> service.modifier(ID, new CategorieDTO(null, "Tracteur", UniteFacturation.JOUR)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'unité de facturation d'une catégorie ne peut pas être modifiée (RG17)");
            assertThat(categorie.getUniteFacturation()).isEqualTo(UniteFacturation.HEURE);
        }

        @Test
        @DisplayName("modifier avec un identifiant du corps différent de l'URL est refusé")
        void modifier_identifiantIncoherent_leveException() {
            assertThatThrownBy(() -> service.modifier(ID, new CategorieDTO(2, "Tracteur", null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'identifiant du corps (2) ne correspond pas à celui de l'URL (1)");
            verify(repository, never()).findById(any());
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

    @Nested
    @DisplayName("Tarifs annuels (RG18, RG19)")
    class Tarifs {

        @Test
        @DisplayName("listerTarifs renvoie les tarifs du plus ancien au plus récent")
        void listerTarifs_trieParAnnee() {
            Categorie categorie = tracteur();
            categorie.ajouterTarif(2026, new BigDecimal("42.00"));
            categorie.ajouterTarif(2025, new BigDecimal("40.00"));
            when(repository.findById(ID)).thenReturn(Optional.of(categorie));

            assertThat(service.listerTarifs(ID)).extracting(Tarif::getAnnee).containsExactly(2025, 2026);
        }

        @Test
        @DisplayName("trouverTarif renvoie le tarif de l'année, ou lève une exception s'il n'existe pas")
        void trouverTarif_existantEtInconnu() {
            Categorie categorie = tracteur();
            categorie.ajouterTarif(2026, new BigDecimal("42.00"));
            when(repository.findById(ID)).thenReturn(Optional.of(categorie));

            assertThat(service.trouverTarif(ID, 2026).getPrixUnitaire()).isEqualByComparingTo("42.00");
            assertThatThrownBy(() -> service.trouverTarif(ID, 2024))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucun tarif pour la catégorie 1 en 2024");
        }

        @Test
        @DisplayName("ajouterTarif enregistre le tarif voté pour une nouvelle année")
        void ajouterTarif_valide_ajoute() {
            Categorie categorie = tracteur();
            when(repository.findById(ID)).thenReturn(Optional.of(categorie));

            Tarif tarif = service.ajouterTarif(ID, new TarifDTO(2026, new BigDecimal("42.5")));

            assertThat(tarif.getAnnee()).isEqualTo(2026);
            assertThat(tarif.getPrixUnitaire()).isEqualByComparingTo("42.50");
            assertThat(categorie.getTarifs()).containsExactly(tarif);
        }

        @Test
        @DisplayName("ajouterTarif refuse une année absente, sans chercher la catégorie")
        void ajouterTarif_anneeNulle_leveException() {
            assertThatThrownBy(() -> service.ajouterTarif(ID, new TarifDTO(null, new BigDecimal("42.00"))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'année du tarif est obligatoire");
            verify(repository, never()).findById(any());
        }

        @Test
        @DisplayName("ajouterTarif refuse une année déjà tarifée (RG18) et garde l'ancien prix")
        void ajouterTarif_anneeExistante_leveException() {
            Categorie categorie = tracteur();
            categorie.ajouterTarif(2026, new BigDecimal("42.00"));
            when(repository.findById(ID)).thenReturn(Optional.of(categorie));

            assertThatThrownBy(() -> service.ajouterTarif(ID, new TarifDTO(2026, new BigDecimal("45.00"))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La catégorie « Tracteur » a déjà un tarif pour l'année 2026 (RG18)");
            assertThat(categorie.tarifPour(2026).getPrixUnitaire()).isEqualByComparingTo("42.00");
        }

        @Test
        @DisplayName("modifierTarif corrige le prix et refuse une année du corps différente de l'URL")
        void modifierTarif_valideEtIncoherent() {
            Categorie categorie = tracteur();
            categorie.ajouterTarif(2026, new BigDecimal("42.00"));
            when(repository.findById(ID)).thenReturn(Optional.of(categorie));

            Tarif modifie = service.modifierTarif(ID, 2026, new TarifDTO(null, new BigDecimal("43.00")));
            assertThat(modifie.getPrixUnitaire()).isEqualByComparingTo("43.00");

            assertThatThrownBy(() -> service.modifierTarif(ID, 2026, new TarifDTO(2025, new BigDecimal("44.00"))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'année du corps (2025) ne correspond pas à celui de l'URL (2026)");
            assertThat(categorie.tarifPour(2026).getPrixUnitaire()).isEqualByComparingTo("43.00");
        }
    }
}

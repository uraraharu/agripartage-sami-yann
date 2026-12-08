package fr.lns.agripartage.model;

import fr.lns.agripartage.model.enums.UniteFacturation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CategorieTest {

    private static final String LIBELLE = "Moissonneuse";

    private static Categorie categorieValide() {
        return new Categorie(LIBELLE, UniteFacturation.HECTARE);
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("une catégorie valide conserve ses données")
        void creation_donneesValides_attributsRenseignes() {
            Categorie categorie = categorieValide();

            assertThat(categorie.getLibelle()).isEqualTo(LIBELLE);
            assertThat(categorie.getUniteFacturation()).isEqualTo(UniteFacturation.HECTARE);
            assertThat(categorie.getId()).isNull();
        }

        @Test
        @DisplayName("les espaces autour du libellé sont retirés")
        void creation_libelleAvecEspaces_estNettoye() {
            Categorie categorie = new Categorie("  Tracteur 130 ch et plus  ", UniteFacturation.HEURE);

            assertThat(categorie.getLibelle()).isEqualTo("Tracteur 130 ch et plus");
        }

        @Test
        @DisplayName("une unité de facturation nulle est refusée (RG17)")
        void creation_uniteNulle_leveException() {
            assertThatThrownBy(() -> new Categorie(LIBELLE, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'unité de facturation est obligatoire");
        }
    }

    @Nested
    @DisplayName("Libellé")
    class Libelle {

        @ParameterizedTest(name = "libellé refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        @DisplayName("un libellé absent ou blanc est refusé")
        void creation_libelleAbsent_leveException(String libelle) {
            assertThatThrownBy(() -> new Categorie(libelle, UniteFacturation.JOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le libellé de la catégorie est obligatoire");
        }

        @Test
        @DisplayName("un libellé de 50 caractères est accepté")
        void creation_libelle50Caracteres_accepte() {
            String libelle = "a".repeat(50);

            assertThat(new Categorie(libelle, UniteFacturation.JOUR).getLibelle()).isEqualTo(libelle);
        }

        @Test
        @DisplayName("un libellé de plus de 50 caractères est refusé")
        void creation_libelleTropLong_leveException() {
            assertThatThrownBy(() -> new Categorie("a".repeat(51), UniteFacturation.JOUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le libellé de la catégorie ne doit pas dépasser 50 caractères");
        }

        @Test
        @DisplayName("le libellé peut être modifié")
        void setLibelle_valeurValide_estModifie() {
            Categorie categorie = categorieValide();

            categorie.setLibelle("Moissonneuse-batteuse");

            assertThat(categorie.getLibelle()).isEqualTo("Moissonneuse-batteuse");
        }

        @Test
        @DisplayName("une modification invalide laisse le libellé inchangé")
        void setLibelle_valeurInvalide_libelleInchange() {
            Categorie categorie = categorieValide();

            assertThatThrownBy(() -> categorie.setLibelle(" "))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(categorie.getLibelle()).isEqualTo(LIBELLE);
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux catégories non persistées ne sont pas égales")
        void equals_sansIdentifiant_differentes() {
            assertThat(categorieValide()).isNotEqualTo(categorieValide());
        }

        @Test
        @DisplayName("une catégorie est égale à elle-même")
        void equals_memeInstance_egale() {
            Categorie categorie = categorieValide();

            assertThat(categorie).isEqualTo(categorie);
            assertThat(categorie.hashCode()).isEqualTo(categorieValide().hashCode());
        }

        @Test
        @DisplayName("toString affiche le libellé et l'unité")
        void toString_contientLibelleEtUnite() {
            assertThat(categorieValide().toString()).contains(LIBELLE, "HECTARE");
        }
    }

    @Test
    @DisplayName("les libellés de l'unité de facturation reprennent le dictionnaire")
    void uniteFacturation_libelles() {
        assertThat(UniteFacturation.HEURE.getLibelle()).isEqualTo("heure");
        assertThat(UniteFacturation.HECTARE.getLibelle()).isEqualTo("hectare");
        assertThat(UniteFacturation.JOUR.getLibelle()).isEqualTo("jour");
    }
}

package fr.lns.agripartage.api.categorie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TarifTest {

    private static final BigDecimal PRIX_2025 = new BigDecimal("132.00");
    private static final BigDecimal PRIX_2026 = new BigDecimal("138.00");

    private Categorie moissonneuse;

    @BeforeEach
    void creerCategorie() {
        moissonneuse = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
    }

    @Nested
    @DisplayName("Ajout d'un tarif à une catégorie")
    class Ajout {

        @Test
        @DisplayName("un tarif valide est rattaché à la catégorie des deux côtés")
        void ajouterTarif_donneesValides_associationBidirectionnelle() {
            Tarif tarif = moissonneuse.ajouterTarif(2026, PRIX_2026);

            assertThat(tarif.getCategorie()).isSameAs(moissonneuse);
            assertThat(tarif.getAnnee()).isEqualTo(2026);
            assertThat(tarif.getPrixUnitaire()).isEqualTo(PRIX_2026);
            assertThat(moissonneuse.getTarifs()).containsExactly(tarif);
        }

        @Test
        @DisplayName("le prix est conservé avec deux décimales")
        void ajouterTarif_prixEntier_misADeuxDecimales() {
            assertThat(moissonneuse.ajouterTarif(2026, new BigDecimal("138")).getPrixUnitaire())
                    .isEqualTo(PRIX_2026);
        }

        @Test
        @DisplayName("un second tarif pour la même année est refusé (RG18)")
        void ajouterTarif_anneeDejaTarifee_leveException() {
            moissonneuse.ajouterTarif(2026, PRIX_2026);

            assertThatThrownBy(() -> moissonneuse.ajouterTarif(2026, new BigDecimal("140.00")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La catégorie « Moissonneuse » a déjà un tarif pour l'année 2026 (RG18)");
            assertThat(moissonneuse.getTarifs()).hasSize(1);
            assertThat(moissonneuse.tarifPour(2026).getPrixUnitaire()).isEqualTo(PRIX_2026);
        }

        @Test
        @DisplayName("les tarifs sont listés par année croissante et la liste n'est pas modifiable")
        void getTarifs_plusieursAnnees_triesEtNonModifiables() {
            Tarif tarif2026 = moissonneuse.ajouterTarif(2026, PRIX_2026);
            Tarif tarif2025 = moissonneuse.ajouterTarif(2025, PRIX_2025);

            assertThat(moissonneuse.getTarifs()).containsExactly(tarif2025, tarif2026);
            assertThatThrownBy(() -> moissonneuse.getTarifs().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("Tarif d'une année (RG19)")
    class TarifPour {

        @Test
        @DisplayName("renvoie le tarif de l'année demandée, les anciens tarifs étant conservés")
        void tarifPour_anneeTarifee_renvoieLeBonTarif() {
            moissonneuse.ajouterTarif(2025, PRIX_2025);
            moissonneuse.ajouterTarif(2026, PRIX_2026);

            assertThat(moissonneuse.tarifPour(2025).getPrixUnitaire()).isEqualTo(PRIX_2025);
            assertThat(moissonneuse.tarifPour(2026).getPrixUnitaire()).isEqualTo(PRIX_2026);
        }

        @Test
        @DisplayName("une année sans tarif est refusée")
        void tarifPour_anneeSansTarif_leveException() {
            moissonneuse.ajouterTarif(2026, PRIX_2026);

            assertThatThrownBy(() -> moissonneuse.tarifPour(2027))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aucun tarif pour la catégorie « Moissonneuse » en 2027");
        }
    }

    @Nested
    @DisplayName("Année")
    class Annee {

        @ParameterizedTest(name = "année acceptée : {0}")
        @ValueSource(ints = {Tarif.ANNEE_MIN, Tarif.ANNEE_MAX})
        @DisplayName("les bornes sont acceptées")
        void ajouterTarif_anneeAuxBornes_acceptee(int annee) {
            assertThat(moissonneuse.ajouterTarif(annee, PRIX_2026).getAnnee()).isEqualTo(annee);
        }

        @ParameterizedTest(name = "année refusée : {0}")
        @ValueSource(ints = {0, -2026, Tarif.ANNEE_MIN - 1, Tarif.ANNEE_MAX + 1})
        @DisplayName("une année hors bornes est refusée et rien n'est ajouté")
        void ajouterTarif_anneeHorsBornes_leveException(int annee) {
            assertThatThrownBy(() -> moissonneuse.ajouterTarif(annee, PRIX_2026))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'année du tarif doit être comprise entre 1900 et 9999 : " + annee);
            assertThat(moissonneuse.getTarifs()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Prix unitaire")
    class Prix {

        @Test
        @DisplayName("un prix absent est refusé")
        void ajouterTarif_prixNul_leveException() {
            assertThatThrownBy(() -> moissonneuse.ajouterTarif(2026, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire du tarif est obligatoire");
            assertThat(moissonneuse.getTarifs()).isEmpty();
        }

        @ParameterizedTest(name = "prix refusé : {0}")
        @ValueSource(strings = {"0", "0.00", "-1.50"})
        @DisplayName("un prix nul ou négatif est refusé")
        void ajouterTarif_prixNonPositif_leveException(String prix) {
            assertThatThrownBy(() -> moissonneuse.ajouterTarif(2026, new BigDecimal(prix)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire du tarif doit être strictement positif");
        }

        @Test
        @DisplayName("le plus petit prix positif (0,01) est accepté")
        void ajouterTarif_prixUnCentime_accepte() {
            assertThat(moissonneuse.ajouterTarif(2026, new BigDecimal("0.01")).getPrixUnitaire())
                    .isEqualTo(new BigDecimal("0.01"));
        }

        @Test
        @DisplayName("un prix avec plus de deux décimales est refusé")
        void ajouterTarif_troisDecimales_leveException() {
            assertThatThrownBy(() -> moissonneuse.ajouterTarif(2026, new BigDecimal("138.005")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire du tarif ne doit pas comporter plus de 2 décimales");
        }

        @Test
        @DisplayName("un prix trop grand pour DECIMAL(8,2) est refusé")
        void ajouterTarif_prixTropGrand_leveException() {
            assertThat(moissonneuse.ajouterTarif(2025, new BigDecimal("999999.99"))).isNotNull();
            assertThatThrownBy(() -> moissonneuse.ajouterTarif(2026, new BigDecimal("1000000.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire du tarif ne doit pas dépasser 999999.99");
        }

        @Test
        @DisplayName("le prix peut être corrigé")
        void setPrixUnitaire_valeurValide_estModifie() {
            Tarif tarif = moissonneuse.ajouterTarif(2026, PRIX_2026);

            tarif.setPrixUnitaire(new BigDecimal("139.50"));

            assertThat(tarif.getPrixUnitaire()).isEqualTo(new BigDecimal("139.50"));
        }

        @Test
        @DisplayName("une correction invalide laisse le prix inchangé")
        void setPrixUnitaire_valeurInvalide_prixInchange() {
            Tarif tarif = moissonneuse.ajouterTarif(2026, PRIX_2026);

            assertThatThrownBy(() -> tarif.setPrixUnitaire(BigDecimal.ZERO))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(tarif.getPrixUnitaire()).isEqualTo(PRIX_2026);
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("des tarifs de catégories non persistées ne sont pas égaux")
        void equals_categoriesNonPersistees_differents() {
            Tarif tarif = moissonneuse.ajouterTarif(2026, PRIX_2026);
            Tarif autre = new Categorie("Tracteur", UniteFacturation.HEURE).ajouterTarif(2026, PRIX_2026);

            assertThat(tarif).isEqualTo(tarif).isNotEqualTo(autre).isNotEqualTo("2026");
            assertThat(tarif.hashCode()).isEqualTo(autre.hashCode());
        }

        @Test
        @DisplayName("toString affiche l'année et le prix sans la catégorie")
        void toString_contientAnneeEtPrix() {
            assertThat(moissonneuse.ajouterTarif(2026, PRIX_2026).toString())
                    .isEqualTo("Tarif{annee=2026, prixUnitaire=138.00}");
        }

        @Test
        @DisplayName("l'identifiant composé compare la catégorie et l'année")
        void identifiant_egalite() {
            Tarif.Identifiant id = new Tarif.Identifiant(1, 2026);

            assertThat(id).isEqualTo(new Tarif.Identifiant(1, 2026))
                    .hasSameHashCodeAs(new Tarif.Identifiant(1, 2026))
                    .isNotEqualTo(new Tarif.Identifiant(1, 2025))
                    .isNotEqualTo(new Tarif.Identifiant(2, 2026))
                    .isNotEqualTo(null);
        }
    }
}

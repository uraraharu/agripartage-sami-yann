package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.personne.Personne;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutilAtteleTest {

    private static final String NUM_INVENTAIRE = "CHA-01";
    private static final String DESIGNATION = "Charrue 4 corps";
    private static final BigDecimal LARGEUR = new BigDecimal("1.60");
    private static final int PUISSANCE_MIN = 110;

    private static Categorie categorie() {
        return new Categorie("Charrue 4 corps", UniteFacturation.HECTARE);
    }

    private static Personne responsable() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC,
                LocalDate.of(2010, 1, 15), 10);
        return new Personne("Peyrat", "Jean", gaec);
    }

    private static OutilAttele outil(BigDecimal largeur, int puissanceMin) {
        return new OutilAttele(NUM_INVENTAIRE, DESIGNATION, categorie(), responsable(), largeur, puissanceMin);
    }

    private static OutilAttele outilValide() {
        return outil(LARGEUR, PUISSANCE_MIN);
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("un outil attelé valide est un matériel disponible avec largeur et puissance minimale (RG9, RG11)")
        void creation_donneesValides_attributsRenseignes() {
            OutilAttele outil = outilValide();

            assertThat(outil).isInstanceOf(Materiel.class).isNotInstanceOf(Automoteur.class);
            assertThat(outil.getNumInventaire()).isEqualTo(NUM_INVENTAIRE);
            assertThat(outil.getEtat()).isEqualTo(EtatMateriel.DISPONIBLE);
            assertThat(outil.getLargeurTravailM()).isEqualByComparingTo("1.60");
            assertThat(outil.getPuissanceMinCh()).isEqualTo(PUISSANCE_MIN);
            assertThat(outil.estAutomoteur()).isFalse();
        }

        @Test
        @DisplayName("les contrôles du matériel s'appliquent aussi à l'outil attelé")
        void creation_responsableNul_leveException() {
            assertThatThrownBy(() -> new OutilAttele(NUM_INVENTAIRE, DESIGNATION, categorie(), null,
                    LARGEUR, PUISSANCE_MIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le responsable du matériel est obligatoire (RG14)");
        }

        @Test
        @DisplayName("toString indique la famille du matériel")
        void toString_nomDeLaClasse() {
            assertThat(outilValide().toString()).startsWith("OutilAttele{numInventaire='CHA-01'");
        }
    }

    @Nested
    @DisplayName("Largeur de travail (RG11)")
    class Largeur {

        @ParameterizedTest(name = "largeur acceptée : {0}")
        @ValueSource(strings = {"0.01", "1.6", "3", "12.50", "999.99"})
        @DisplayName("une largeur strictement positive, à deux décimales au plus, est acceptée")
        void creation_largeurValide_acceptee(String largeur) {
            OutilAttele outil = outil(new BigDecimal(largeur), PUISSANCE_MIN);

            assertThat(outil.getLargeurTravailM()).isEqualByComparingTo(largeur);
            assertThat(outil.getLargeurTravailM().scale()).isEqualTo(2);
        }

        @Test
        @DisplayName("une largeur absente est refusée")
        void creation_largeurNulle_leveException() {
            assertThatThrownBy(() -> outil(null, PUISSANCE_MIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La largeur de travail est obligatoire");
        }

        @ParameterizedTest(name = "largeur refusée : {0}")
        @ValueSource(strings = {"0", "0.00", "-1.5"})
        @DisplayName("une largeur nulle ou négative est refusée")
        void creation_largeurNonPositive_leveException(String largeur) {
            assertThatThrownBy(() -> outil(new BigDecimal(largeur), PUISSANCE_MIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La largeur de travail doit être strictement positive");
        }

        @Test
        @DisplayName("une largeur à trois décimales est refusée")
        void creation_largeurTroisDecimales_leveException() {
            assertThatThrownBy(() -> outil(new BigDecimal("1.605"), PUISSANCE_MIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La largeur de travail ne doit pas comporter plus de 2 décimales");
        }

        @Test
        @DisplayName("une largeur trop grande pour DECIMAL(5,2) est refusée")
        void creation_largeurTropGrande_leveException() {
            assertThatThrownBy(() -> outil(new BigDecimal("1000.00"), PUISSANCE_MIN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La largeur de travail ne doit pas dépasser 999.99 m");
        }

        @Test
        @DisplayName("la largeur peut être corrigée ; une correction refusée la laisse inchangée")
        void setLargeurTravailM_modification() {
            OutilAttele outil = outilValide();

            outil.setLargeurTravailM(new BigDecimal("2.4"));
            assertThat(outil.getLargeurTravailM()).isEqualByComparingTo("2.40");

            assertThatThrownBy(() -> outil.setLargeurTravailM(BigDecimal.ZERO))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(outil.getLargeurTravailM()).isEqualByComparingTo("2.40");
        }
    }

    @Nested
    @DisplayName("Puissance minimale du tracteur (RG11)")
    class PuissanceMinimale {

        @ParameterizedTest(name = "puissance refusée : {0}")
        @ValueSource(ints = {0, -1, -110})
        @DisplayName("une puissance minimale nulle ou négative est refusée à la création")
        void creation_puissanceNonPositive_leveException(int puissance) {
            assertThatThrownBy(() -> outil(LARGEUR, puissance))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La puissance minimale du tracteur doit être strictement positive : " + puissance);
        }

        @Test
        @DisplayName("une puissance minimale de 1 ch est acceptée")
        void creation_puissance1_acceptee() {
            assertThat(outil(LARGEUR, 1).getPuissanceMinCh()).isEqualTo(1);
        }

        @Test
        @DisplayName("la puissance minimale peut être corrigée ; une correction refusée la laisse inchangée")
        void setPuissanceMinCh_modification() {
            OutilAttele outil = outilValide();

            outil.setPuissanceMinCh(130);
            assertThat(outil.getPuissanceMinCh()).isEqualTo(130);

            assertThatThrownBy(() -> outil.setPuissanceMinCh(0))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(outil.getPuissanceMinCh()).isEqualTo(130);
        }
    }
}

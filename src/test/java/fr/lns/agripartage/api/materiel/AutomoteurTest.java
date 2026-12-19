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

class AutomoteurTest {

    private static final String NUM_INVENTAIRE = "MOI-01";
    private static final String DESIGNATION = "Moissonneuse";
    private static final int PUISSANCE = 300;
    private static final BigDecimal COMPTEUR = new BigDecimal("2314.5");

    private static Categorie categorie() {
        return new Categorie("Moissonneuse-batteuse", UniteFacturation.HECTARE);
    }

    private static Personne responsable() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC,
                LocalDate.of(2010, 1, 15), 10);
        return new Personne("Peyrat", "Jean", gaec);
    }

    private static Automoteur automoteur(int puissance, BigDecimal compteur) {
        return new Automoteur(NUM_INVENTAIRE, DESIGNATION, categorie(), responsable(), puissance, compteur);
    }

    private static Automoteur automoteurValide() {
        return automoteur(PUISSANCE, COMPTEUR);
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("un automoteur valide est un matériel disponible avec puissance et compteur (RG9, RG10)")
        void creation_donneesValides_attributsRenseignes() {
            Automoteur automoteur = automoteurValide();

            assertThat(automoteur).isInstanceOf(Materiel.class);
            assertThat(automoteur.getNumInventaire()).isEqualTo(NUM_INVENTAIRE);
            assertThat(automoteur.getEtat()).isEqualTo(EtatMateriel.DISPONIBLE);
            assertThat(automoteur.getPuissanceCh()).isEqualTo(PUISSANCE);
            assertThat(automoteur.getCompteurHoraire()).isEqualByComparingTo("2314.5");
            assertThat(automoteur.getImmatriculation()).isNull();
            assertThat(automoteur.estAutomoteur()).isTrue();
        }

        @Test
        @DisplayName("les contrôles du matériel s'appliquent aussi à l'automoteur")
        void creation_numeroInvalide_leveException() {
            assertThatThrownBy(() -> new Automoteur("moi-1", DESIGNATION, categorie(), responsable(),
                    PUISSANCE, COMPTEUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageStartingWith("Le numéro d'inventaire doit respecter le format XXX-NN");
        }

        @Test
        @DisplayName("toString indique la famille du matériel")
        void toString_nomDeLaClasse() {
            assertThat(automoteurValide().toString()).startsWith("Automoteur{numInventaire='MOI-01'");
        }
    }

    @Nested
    @DisplayName("Puissance (RG10)")
    class Puissance {

        @ParameterizedTest(name = "puissance refusée : {0}")
        @ValueSource(ints = {0, -1, -300})
        @DisplayName("une puissance nulle ou négative est refusée à la création")
        void creation_puissanceNonPositive_leveException(int puissance) {
            assertThatThrownBy(() -> automoteur(puissance, COMPTEUR))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La puissance doit être strictement positive : " + puissance);
        }

        @Test
        @DisplayName("la puissance minimale de 1 ch est acceptée")
        void creation_puissance1_acceptee() {
            assertThat(automoteur(1, COMPTEUR).getPuissanceCh()).isEqualTo(1);
        }

        @Test
        @DisplayName("une modification refusée laisse la puissance inchangée")
        void setPuissanceCh_nulle_inchangee() {
            Automoteur automoteur = automoteurValide();

            automoteur.setPuissanceCh(130);
            assertThatThrownBy(() -> automoteur.setPuissanceCh(0))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(automoteur.getPuissanceCh()).isEqualTo(130);
        }
    }

    @Nested
    @DisplayName("Compteur horaire à la création")
    class CompteurInitial {

        @ParameterizedTest(name = "compteur accepté : {0}")
        @ValueSource(strings = {"0", "0.0", "2314.5", "2323", "9999999.9"})
        @DisplayName("un compteur positif ou nul, à une décimale, est accepté")
        void creation_compteurValide_accepte(String compteur) {
            Automoteur automoteur = automoteur(PUISSANCE, new BigDecimal(compteur));

            assertThat(automoteur.getCompteurHoraire()).isEqualByComparingTo(compteur);
            assertThat(automoteur.getCompteurHoraire().scale()).isEqualTo(1);
        }

        @Test
        @DisplayName("un compteur absent est refusé")
        void creation_compteurNul_leveException() {
            assertThatThrownBy(() -> automoteur(PUISSANCE, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur horaire est obligatoire");
        }

        @Test
        @DisplayName("un compteur négatif est refusé")
        void creation_compteurNegatif_leveException() {
            assertThatThrownBy(() -> automoteur(PUISSANCE, new BigDecimal("-0.1")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur horaire ne peut pas être négatif");
        }

        @Test
        @DisplayName("un compteur à deux décimales est refusé")
        void creation_compteurDeuxDecimales_leveException() {
            assertThatThrownBy(() -> automoteur(PUISSANCE, new BigDecimal("2314.55")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur horaire ne doit pas comporter plus de 1 décimale");
        }

        @Test
        @DisplayName("un compteur trop grand pour DECIMAL(8,1) est refusé")
        void creation_compteurTropGrand_leveException() {
            assertThatThrownBy(() -> automoteur(PUISSANCE, new BigDecimal("10000000.0")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur horaire ne doit pas dépasser 9999999.9");
        }
    }

    @Nested
    @DisplayName("Relevé du compteur (RG15)")
    class ReleveCompteur {

        @Test
        @DisplayName("un relevé supérieur met le compteur à jour")
        void enregistrerCompteur_superieur_misAJour() {
            Automoteur automoteur = automoteurValide();

            automoteur.enregistrerCompteur(new BigDecimal("2323.0"));

            assertThat(automoteur.getCompteurHoraire()).isEqualByComparingTo("2323.0");
        }

        @Test
        @DisplayName("un relevé égal au compteur actuel est accepté")
        void enregistrerCompteur_egal_accepte() {
            Automoteur automoteur = automoteurValide();

            automoteur.enregistrerCompteur(new BigDecimal("2314.50"));

            assertThat(automoteur.getCompteurHoraire()).isEqualByComparingTo(COMPTEUR);
        }

        @Test
        @DisplayName("un relevé inférieur est refusé et laisse le compteur inchangé")
        void enregistrerCompteur_inferieur_leveException() {
            Automoteur automoteur = automoteurValide();

            assertThatThrownBy(() -> automoteur.enregistrerCompteur(new BigDecimal("2314.4")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur horaire ne peut qu'augmenter : relevé 2314.4 h inférieur "
                            + "au compteur actuel 2314.5 h (RG15)");
            assertThat(automoteur.getCompteurHoraire()).isEqualByComparingTo(COMPTEUR);
        }

        @Test
        @DisplayName("un relevé invalide est refusé et laisse le compteur inchangé")
        void enregistrerCompteur_invalide_leveException() {
            Automoteur automoteur = automoteurValide();

            assertThatThrownBy(() -> automoteur.enregistrerCompteur(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur horaire est obligatoire");
            assertThatThrownBy(() -> automoteur.enregistrerCompteur(new BigDecimal("2400.25")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le compteur horaire ne doit pas comporter plus de 1 décimale");
            assertThat(automoteur.getCompteurHoraire()).isEqualByComparingTo(COMPTEUR);
        }
    }

    @Nested
    @DisplayName("Immatriculation (RG10)")
    class Immatriculation {

        @Test
        @DisplayName("l'immatriculation est nettoyée et mise en majuscules")
        void setImmatriculation_valeur_normalisee() {
            Automoteur automoteur = automoteurValide();

            automoteur.setImmatriculation("  ab-123-cd ");

            assertThat(automoteur.getImmatriculation()).isEqualTo("AB-123-CD");
        }

        @ParameterizedTest(name = "effacée par : \"{0}\"")
        @ValueSource(strings = {"", "   "})
        @DisplayName("une immatriculation blanche efface la valeur")
        void setImmatriculation_blanche_effacee(String valeur) {
            Automoteur automoteur = automoteurValide();
            automoteur.setImmatriculation("AB-123-CD");

            automoteur.setImmatriculation(valeur);

            assertThat(automoteur.getImmatriculation()).isNull();
        }

        @Test
        @DisplayName("null efface l'immatriculation (elle est facultative)")
        void setImmatriculation_null_effacee() {
            Automoteur automoteur = automoteurValide();
            automoteur.setImmatriculation("AB-123-CD");

            automoteur.setImmatriculation(null);

            assertThat(automoteur.getImmatriculation()).isNull();
        }

        @Test
        @DisplayName("10 caractères sont acceptés, 11 sont refusés sans changer la valeur")
        void setImmatriculation_limiteLongueur() {
            Automoteur automoteur = automoteurValide();

            automoteur.setImmatriculation("A".repeat(10));
            assertThat(automoteur.getImmatriculation()).hasSize(10);

            assertThatThrownBy(() -> automoteur.setImmatriculation("B".repeat(11)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'immatriculation ne doit pas dépasser 10 caractères");
            assertThat(automoteur.getImmatriculation()).isEqualTo("A".repeat(10));
        }
    }
}

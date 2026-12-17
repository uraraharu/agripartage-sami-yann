package fr.lns.agripartage.api.salarie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TauxHoraireTest {

    private static final BigDecimal TAUX_2025 = new BigDecimal("29.50");
    private static final BigDecimal TAUX_2026 = new BigDecimal("31.00");

    private Salarie thomas;

    @BeforeEach
    void creerSalarie() {
        thomas = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
    }

    @Nested
    @DisplayName("Ajout d'un taux horaire à un salarié (RG36)")
    class Ajout {

        @Test
        @DisplayName("un taux horaire valide est rattaché au salarié des deux côtés")
        void ajouterTauxHoraire_donneesValides_associationBidirectionnelle() {
            TauxHoraire taux = thomas.ajouterTauxHoraire(2026, TAUX_2026);

            assertThat(taux.getSalarie()).isSameAs(thomas);
            assertThat(taux.getAnnee()).isEqualTo(2026);
            assertThat(taux.getTauxHoraire()).isEqualTo(TAUX_2026);
            assertThat(thomas.getTauxHoraires()).containsExactly(taux);
        }

        @Test
        @DisplayName("le taux est conservé avec deux décimales")
        void ajouterTauxHoraire_tauxEntier_misADeuxDecimales() {
            assertThat(thomas.ajouterTauxHoraire(2026, new BigDecimal("31")).getTauxHoraire())
                    .isEqualTo(TAUX_2026);
        }

        @Test
        @DisplayName("un second taux horaire pour la même année est refusé")
        void ajouterTauxHoraire_anneeDejaRenseignee_leveException() {
            thomas.ajouterTauxHoraire(2026, TAUX_2026);

            assertThatThrownBy(() -> thomas.ajouterTauxHoraire(2026, new BigDecimal("32.00")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le salarié « S02 » a déjà un taux horaire pour l'année 2026");
            assertThat(thomas.getTauxHoraires()).hasSize(1);
            assertThat(thomas.tauxPour(2026).getTauxHoraire()).isEqualTo(TAUX_2026);
        }

        @Test
        @DisplayName("les taux horaires sont listés par année croissante et la liste n'est pas modifiable")
        void getTauxHoraires_plusieursAnnees_triesEtNonModifiables() {
            TauxHoraire taux2026 = thomas.ajouterTauxHoraire(2026, TAUX_2026);
            TauxHoraire taux2025 = thomas.ajouterTauxHoraire(2025, TAUX_2025);

            assertThat(thomas.getTauxHoraires()).containsExactly(taux2025, taux2026);
            assertThatThrownBy(() -> thomas.getTauxHoraires().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("Taux d'une année (tauxPour)")
    class TauxPour {

        @Test
        @DisplayName("renvoie le taux de l'année demandée, les anciens taux étant conservés")
        void tauxPour_anneeRenseignee_renvoieLeBonTaux() {
            thomas.ajouterTauxHoraire(2025, TAUX_2025);
            thomas.ajouterTauxHoraire(2026, TAUX_2026);

            assertThat(thomas.tauxPour(2025).getTauxHoraire()).isEqualTo(TAUX_2025);
            assertThat(thomas.tauxPour(2026).getTauxHoraire()).isEqualTo(TAUX_2026);
        }

        @Test
        @DisplayName("une année sans taux horaire est refusée")
        void tauxPour_anneeSansTaux_leveException() {
            thomas.ajouterTauxHoraire(2026, TAUX_2026);

            assertThatThrownBy(() -> thomas.tauxPour(2027))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aucun taux horaire pour le salarié « S02 » en 2027");
        }
    }

    @Nested
    @DisplayName("Année")
    class Annee {

        @ParameterizedTest(name = "année acceptée : {0}")
        @ValueSource(ints = {TauxHoraire.ANNEE_MIN, TauxHoraire.ANNEE_MAX})
        @DisplayName("les bornes sont acceptées")
        void ajouterTauxHoraire_anneeAuxBornes_acceptee(int annee) {
            assertThat(thomas.ajouterTauxHoraire(annee, TAUX_2026).getAnnee()).isEqualTo(annee);
        }

        @ParameterizedTest(name = "année refusée : {0}")
        @ValueSource(ints = {0, -2026, TauxHoraire.ANNEE_MIN - 1, TauxHoraire.ANNEE_MAX + 1})
        @DisplayName("une année hors bornes est refusée et rien n'est ajouté")
        void ajouterTauxHoraire_anneeHorsBornes_leveException(int annee) {
            assertThatThrownBy(() -> thomas.ajouterTauxHoraire(annee, TAUX_2026))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'année du taux horaire doit être comprise entre 1900 et 9999 : " + annee);
            assertThat(thomas.getTauxHoraires()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Taux horaire")
    class Montant {

        @Test
        @DisplayName("un taux absent est refusé")
        void ajouterTauxHoraire_tauxNul_leveException() {
            assertThatThrownBy(() -> thomas.ajouterTauxHoraire(2026, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le taux horaire est obligatoire");
            assertThat(thomas.getTauxHoraires()).isEmpty();
        }

        @ParameterizedTest(name = "taux refusé : {0}")
        @ValueSource(strings = {"0", "0.00", "-1.50"})
        @DisplayName("un taux nul ou négatif est refusé")
        void ajouterTauxHoraire_tauxNonPositif_leveException(String taux) {
            assertThatThrownBy(() -> thomas.ajouterTauxHoraire(2026, new BigDecimal(taux)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le taux horaire doit être strictement positif");
        }

        @Test
        @DisplayName("le plus petit taux positif (0,01) est accepté")
        void ajouterTauxHoraire_tauxUnCentime_accepte() {
            assertThat(thomas.ajouterTauxHoraire(2026, new BigDecimal("0.01")).getTauxHoraire())
                    .isEqualTo(new BigDecimal("0.01"));
        }

        @Test
        @DisplayName("un taux avec plus de deux décimales est refusé")
        void ajouterTauxHoraire_troisDecimales_leveException() {
            assertThatThrownBy(() -> thomas.ajouterTauxHoraire(2026, new BigDecimal("31.005")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le taux horaire ne doit pas comporter plus de 2 décimales");
        }

        @Test
        @DisplayName("un taux trop grand pour DECIMAL(6,2) est refusé")
        void ajouterTauxHoraire_tauxTropGrand_leveException() {
            assertThat(thomas.ajouterTauxHoraire(2025, new BigDecimal("9999.99"))).isNotNull();
            assertThatThrownBy(() -> thomas.ajouterTauxHoraire(2026, new BigDecimal("10000.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le taux horaire ne doit pas dépasser 9999.99");
        }

        @Test
        @DisplayName("le taux horaire peut être corrigé")
        void setTauxHoraire_valeurValide_estModifie() {
            TauxHoraire taux = thomas.ajouterTauxHoraire(2026, TAUX_2026);

            taux.setTauxHoraire(new BigDecimal("32.50"));

            assertThat(taux.getTauxHoraire()).isEqualTo(new BigDecimal("32.50"));
        }

        @Test
        @DisplayName("une correction invalide laisse le taux inchangé")
        void setTauxHoraire_valeurInvalide_tauxInchange() {
            TauxHoraire taux = thomas.ajouterTauxHoraire(2026, TAUX_2026);

            assertThatThrownBy(() -> taux.setTauxHoraire(BigDecimal.ZERO))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(taux.getTauxHoraire()).isEqualTo(TAUX_2026);
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux taux d'un même salarié et d'une même année sont égaux")
        void equals_memeSalarieMemeAnnee_egaux() {
            TauxHoraire taux = thomas.ajouterTauxHoraire(2026, TAUX_2026);
            TauxHoraire autreAnnee = thomas.ajouterTauxHoraire(2025, TAUX_2025);
            TauxHoraire autreSalarie = new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER)
                    .ajouterTauxHoraire(2026, TAUX_2026);

            assertThat(taux).isEqualTo(taux).isNotEqualTo(autreAnnee).isNotEqualTo(autreSalarie).isNotEqualTo("2026");
            assertThat(taux.hashCode()).isEqualTo(autreSalarie.hashCode());
        }

        @Test
        @DisplayName("toString affiche l'année et le taux horaire sans le salarié")
        void toString_contientAnneeEtTaux() {
            assertThat(thomas.ajouterTauxHoraire(2026, TAUX_2026).toString())
                    .isEqualTo("TauxHoraire{annee=2026, tauxHoraire=31.00}");
        }

        @Test
        @DisplayName("l'identifiant composé compare le matricule et l'année")
        void identifiant_egalite() {
            TauxHoraire.Identifiant id = new TauxHoraire.Identifiant("S02", 2026);

            assertThat(id).isEqualTo(new TauxHoraire.Identifiant("S02", 2026))
                    .hasSameHashCodeAs(new TauxHoraire.Identifiant("S02", 2026))
                    .isNotEqualTo(new TauxHoraire.Identifiant("S02", 2025))
                    .isNotEqualTo(new TauxHoraire.Identifiant("S03", 2026))
                    .isNotEqualTo(null);
        }
    }
}

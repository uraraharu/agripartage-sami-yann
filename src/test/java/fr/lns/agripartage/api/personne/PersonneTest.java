package fr.lns.agripartage.api.personne;

import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PersonneTest {

    private static final String NOM = "Peyrat";
    private static final String PRENOM = "Jean";
    private static final String TEL = "0612345678";
    private static final String EMAIL = "jean.peyrat@gaec-trois-chenes.fr";

    private static Exploitation exploitationValide() {
        return new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
    }

    private static Personne personneValide() {
        return new Personne(NOM, PRENOM, exploitationValide());
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("une personne valide conserve ses données obligatoires et ses valeurs par défaut")
        void creation_donneesValides_attributsRenseignes() {
            Exploitation exploitation = exploitationValide();
            Personne personne = new Personne(NOM, PRENOM, exploitation);

            assertThat(personne.getId()).isNull();
            assertThat(personne.getNom()).isEqualTo(NOM);
            assertThat(personne.getPrenom()).isEqualTo(PRENOM);
            assertThat(personne.getExploitation()).isEqualTo(exploitation);
            assertThat(personne.getTelPortable()).isNull();
            assertThat(personne.getEmail()).isNull();
            assertThat(personne.isEstRepresentant()).isFalse();
        }

        @Test
        @DisplayName("les espaces autour du nom et du prénom sont retirés")
        void creation_textesAvecEspaces_sontNettoyes() {
            Personne personne = new Personne("  Peyrat  ", "  Jean ", exploitationValide());

            assertThat(personne.getNom()).isEqualTo(NOM);
            assertThat(personne.getPrenom()).isEqualTo(PRENOM);
        }

        @Test
        @DisplayName("une exploitation nulle est refusée (RG4)")
        void creation_exploitationNulle_leveException() {
            assertThatThrownBy(() -> new Personne(NOM, PRENOM, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'exploitation est obligatoire");
        }
    }

    @Nested
    @DisplayName("Nom et prénom")
    class NomPrenom {

        @ParameterizedTest(name = "nom refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        @DisplayName("un nom absent ou blanc est refusé")
        void nom_absent_leveException(String nom) {
            assertThatThrownBy(() -> new Personne(nom, PRENOM, exploitationValide()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le nom de la personne est obligatoire");
        }

        @ParameterizedTest(name = "prénom refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        @DisplayName("un prénom absent ou blanc est refusé")
        void prenom_absent_leveException(String prenom) {
            assertThatThrownBy(() -> new Personne(NOM, prenom, exploitationValide()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prénom de la personne est obligatoire");
        }

        @Test
        @DisplayName("un nom de 50 caractères est accepté, 51 refusé")
        void nom_longueurLimite() {
            Personne personne = personneValide();
            personne.setNom("a".repeat(50));
            assertThat(personne.getNom()).hasSize(50);

            assertThatThrownBy(() -> personne.setNom("a".repeat(51)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le nom de la personne ne doit pas dépasser 50 caractères");
        }

        @Test
        @DisplayName("un prénom de 50 caractères est accepté, 51 refusé")
        void prenom_longueurLimite() {
            Personne personne = personneValide();
            personne.setPrenom("a".repeat(50));
            assertThat(personne.getPrenom()).hasSize(50);

            assertThatThrownBy(() -> personne.setPrenom("a".repeat(51)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prénom de la personne ne doit pas dépasser 50 caractères");
        }

        @Test
        @DisplayName("une modification invalide laisse l'ancienne valeur intacte")
        void modificationInvalide_conserveAncienneValeur() {
            Personne personne = personneValide();

            assertThatThrownBy(() -> personne.setNom(" ")).isInstanceOf(IllegalArgumentException.class);
            assertThat(personne.getNom()).isEqualTo(NOM);

            assertThatThrownBy(() -> personne.setPrenom(" ")).isInstanceOf(IllegalArgumentException.class);
            assertThat(personne.getPrenom()).isEqualTo(PRENOM);
        }
    }

    @Nested
    @DisplayName("Téléphone portable")
    class Telephone {

        @Test
        @DisplayName("un numéro valide est enregistré sans espaces superflus")
        void setTelPortable_valide_nettoye() {
            Personne personne = personneValide();

            personne.setTelPortable("  06 12 34 56 78  ");

            assertThat(personne.getTelPortable()).isEqualTo("06 12 34 56 78");
        }

        @ParameterizedTest(name = "téléphone effacé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("un numéro nul ou blanc efface le téléphone")
        void setTelPortable_absent_devientNull(String tel) {
            Personne personne = personneValide();
            personne.setTelPortable(TEL);

            personne.setTelPortable(tel);

            assertThat(personne.getTelPortable()).isNull();
        }

        @Test
        @DisplayName("un numéro de 15 caractères est accepté, 16 refusé")
        void setTelPortable_longueurLimite() {
            Personne personne = personneValide();
            personne.setTelPortable("+33 612 345 678");
            assertThat(personne.getTelPortable()).hasSize(15);

            assertThatThrownBy(() -> personne.setTelPortable("0123456789012345"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro de téléphone portable ne doit pas dépasser 15 caractères");
            assertThat(personne.getTelPortable()).isEqualTo("+33 612 345 678");
        }

        @ParameterizedTest(name = "format invalide : \"{0}\"")
        @ValueSource(strings = {"abc", "06@12", "tel:0612"})
        @DisplayName("un format de téléphone invalide est refusé")
        void setTelPortable_formatInvalide_leveException(String tel) {
            Personne personne = personneValide();
            personne.setTelPortable(TEL);

            assertThatThrownBy(() -> personne.setTelPortable(tel))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le format du téléphone portable est invalide");
            assertThat(personne.getTelPortable()).isEqualTo(TEL);
        }
    }

    @Nested
    @DisplayName("Adresse mail")
    class Email {

        @Test
        @DisplayName("une adresse valide est enregistrée sans espaces superflus")
        void setEmail_valide_nettoyee() {
            Personne personne = personneValide();

            personne.setEmail("  " + EMAIL + "  ");

            assertThat(personne.getEmail()).isEqualTo(EMAIL);
        }

        @ParameterizedTest(name = "email effacé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("une adresse nulle ou blanche efface l'email")
        void setEmail_absent_devientNull(String email) {
            Personne personne = personneValide();
            personne.setEmail(EMAIL);

            personne.setEmail(email);

            assertThat(personne.getEmail()).isNull();
        }

        @Test
        @DisplayName("une adresse de 100 caractères est acceptée, 101 refusée")
        void setEmail_longueurLimite() {
            Personne personne = personneValide();
            String domaine = "@cuma.fr";
            String email100 = "a".repeat(100 - domaine.length()) + domaine;
            personne.setEmail(email100);
            assertThat(personne.getEmail()).hasSize(100);

            String email101 = "a".repeat(101 - domaine.length()) + domaine;
            assertThatThrownBy(() -> personne.setEmail(email101))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'adresse mail ne doit pas dépasser 100 caractères");
            assertThat(personne.getEmail()).isEqualTo(email100);
        }

        @ParameterizedTest(name = "email invalide : \"{0}\"")
        @ValueSource(strings = {"jean", "jean@", "@cuma.fr", "jean@cuma", "jean peyrat@cuma.fr"})
        @DisplayName("une adresse mail mal formée est refusée")
        void setEmail_formatInvalide_leveException(String email) {
            Personne personne = personneValide();
            personne.setEmail(EMAIL);

            assertThatThrownBy(() -> personne.setEmail(email))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'adresse mail n'a pas un format valide");
            assertThat(personne.getEmail()).isEqualTo(EMAIL);
        }
    }

    @Nested
    @DisplayName("Exploitation et représentant (RG4, RG5)")
    class ExploitationEtRepresentant {

        @Test
        @DisplayName("le rattachement à une exploitation peut être modifié si non nul")
        void setExploitation_valide_modifiee() {
            Personne personne = personneValide();
            Exploitation autre = new Exploitation("12345678900011", "EARL du Moulin",
                    FormeJuridique.EARL, LocalDate.of(2022, 1, 10), 2);

            personne.setExploitation(autre);

            assertThat(personne.getExploitation()).isEqualTo(autre);
        }

        @Test
        @DisplayName("un changement d'exploitation nul est refusé et conserve l'ancienne")
        void setExploitation_nulle_conserveAncienne() {
            Personne personne = personneValide();

            assertThatThrownBy(() -> personne.setExploitation(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'exploitation est obligatoire");
            assertThat(personne.getExploitation()).isEqualTo(exploitationValide());
        }

        @Test
        @DisplayName("le statut de représentant est modifiable")
        void setEstRepresentant_modifieStatut() {
            Personne personne = personneValide();

            personne.setEstRepresentant(true);
            assertThat(personne.isEstRepresentant()).isTrue();

            personne.setEstRepresentant(false);
            assertThat(personne.isEstRepresentant()).isFalse();
        }

        @Test
        @DisplayName("désigner une deuxième personne représentante via setEstRepresentant est refusé (RG5)")
        void setEstRepresentant_secondRepresentantMemeExploitation_leveException() {
            Exploitation gaec = exploitationValide();
            Personne jean = new Personne("Peyrat", "Jean", gaec);
            Personne alain = new Personne("Peyrat", "Alain", gaec);
            jean.setEstRepresentant(true);

            assertThatThrownBy(() -> alain.setEstRepresentant(true))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'exploitation 81234567800019 a déjà un représentant (RG5)");
            assertThat(alain.isEstRepresentant()).isFalse();
            assertThat(gaec.getRepresentant()).isEqualTo(jean);
        }

        @Test
        @DisplayName("changer l'exploitation du représentant actuel est refusé (RG5)")
        void setExploitation_representantActuel_leveException() {
            Exploitation gaec = exploitationValide();
            Exploitation autre = new Exploitation("12345678900011", "EARL du Moulin",
                    FormeJuridique.EARL, LocalDate.of(2022, 1, 10), 2);
            Personne jean = new Personne("Peyrat", "Jean", gaec);
            jean.setEstRepresentant(true);

            assertThatThrownBy(() -> jean.setExploitation(autre))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Impossible de retirer le représentant de l'exploitation ; désignez d'abord un autre représentant (RG5)");
            assertThat(jean.getExploitation()).isEqualTo(gaec);
            assertThat(autre.getMembres()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux personnes non persistées ne sont pas égales")
        void equals_sansIdentifiant_differentes() {
            assertThat(personneValide()).isNotEqualTo(personneValide());
        }

        @Test
        @DisplayName("une personne est égale à elle-même")
        void equals_memeInstance_egale() {
            Personne personne = personneValide();

            assertThat(personne).isEqualTo(personne);
            assertThat(personne).isNotEqualTo(null);
            assertThat(personne.hashCode()).isEqualTo(personneValide().hashCode());
        }

        @Test
        @DisplayName("toString affiche nom, prénom et statut représentant sans charger l'exploitation")
        void toString_contientDonneesPrincipales() {
            Personne personne = personneValide();
            personne.setEstRepresentant(true);

            assertThat(personne.toString())
                    .contains(NOM, PRENOM, "estRepresentant=true")
                    .doesNotContain("GAEC");
        }
    }
}

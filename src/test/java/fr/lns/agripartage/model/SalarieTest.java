package fr.lns.agripartage.model;

import fr.lns.agripartage.model.enums.Poste;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SalarieTest {

    private static final String MATRICULE = "S02";
    private static final String NOM = "Brousse";
    private static final String PRENOM = "Thomas";

    private static Salarie salarieValide() {
        return new Salarie(MATRICULE, NOM, PRENOM, Poste.CHAUFFEUR_MECANICIEN);
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("un salarié valide conserve ses données")
        void creation_donneesValides_attributsRenseignes() {
            Salarie salarie = salarieValide();

            assertThat(salarie.getMatricule()).isEqualTo(MATRICULE);
            assertThat(salarie.getNom()).isEqualTo(NOM);
            assertThat(salarie.getPrenom()).isEqualTo(PRENOM);
            assertThat(salarie.getPoste()).isEqualTo(Poste.CHAUFFEUR_MECANICIEN);
            assertThat(salarie.getDateEmbauche()).isNull();
        }

        @Test
        @DisplayName("les espaces autour des textes sont retirés")
        void creation_textesAvecEspaces_sontNettoyes() {
            Salarie salarie = new Salarie(" S03 ", "  Faure ", " Kévin  ", Poste.MECANICIEN_ATELIER);

            assertThat(salarie.getMatricule()).isEqualTo("S03");
            assertThat(salarie.getNom()).isEqualTo("Faure");
            assertThat(salarie.getPrenom()).isEqualTo("Kévin");
        }

        @Test
        @DisplayName("un poste nul est refusé")
        void creation_posteNul_leveException() {
            assertThatThrownBy(() -> new Salarie(MATRICULE, NOM, PRENOM, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le poste du salarié est obligatoire");
        }
    }

    @Nested
    @DisplayName("Matricule (RG36)")
    class Matricule {

        @ParameterizedTest(name = "matricule absent : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("un matricule absent ou blanc est refusé")
        void matricule_absent_leveException(String matricule) {
            assertThatThrownBy(() -> new Salarie(matricule, NOM, PRENOM, Poste.CHAUFFEUR_MECANICIEN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le matricule du salarié est obligatoire");
        }

        @ParameterizedTest(name = "matricule mal formé : \"{0}\"")
        @ValueSource(strings = {"S2", "S002", "s02", "X02", "SAB", "02"})
        @DisplayName("un matricule hors format SNN est refusé")
        void matricule_malForme_leveException(String matricule) {
            assertThatThrownBy(() -> new Salarie(matricule, NOM, PRENOM, Poste.CHAUFFEUR_MECANICIEN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageStartingWith("Le matricule doit respecter le format SNN");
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
            assertThatThrownBy(() -> new Salarie(MATRICULE, nom, PRENOM, Poste.CHAUFFEUR_MECANICIEN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le nom du salarié est obligatoire");
        }

        @ParameterizedTest(name = "prénom refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        @DisplayName("un prénom absent ou blanc est refusé")
        void prenom_absent_leveException(String prenom) {
            assertThatThrownBy(() -> new Salarie(MATRICULE, NOM, prenom, Poste.CHAUFFEUR_MECANICIEN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prénom du salarié est obligatoire");
        }

        @Test
        @DisplayName("un nom de 50 caractères est accepté, 51 refusé")
        void nom_longueurLimite() {
            Salarie salarie = salarieValide();
            salarie.setNom("a".repeat(50));
            assertThat(salarie.getNom()).hasSize(50);

            assertThatThrownBy(() -> salarie.setNom("a".repeat(51)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le nom du salarié ne doit pas dépasser 50 caractères");
        }

        @Test
        @DisplayName("un prénom de 51 caractères est refusé")
        void prenom_tropLong_leveException() {
            Salarie salarie = salarieValide();

            assertThatThrownBy(() -> salarie.setPrenom("a".repeat(51)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prénom du salarié ne doit pas dépasser 50 caractères");
        }

        @Test
        @DisplayName("une modification invalide laisse l'ancienne valeur intacte")
        void modificationInvalide_conserveAncienneValeur() {
            Salarie salarie = salarieValide();

            assertThatThrownBy(() -> salarie.setNom(" ")).isInstanceOf(IllegalArgumentException.class);
            assertThat(salarie.getNom()).isEqualTo(NOM);
        }
    }

    @Nested
    @DisplayName("Poste et date d'embauche")
    class PosteEtEmbauche {

        @Test
        @DisplayName("seul un chauffeur-mécanicien peut conduire (RG37)")
        void peutConduire_selonPoste() {
            Salarie salarie = salarieValide();
            assertThat(salarie.peutConduire()).isTrue();

            salarie.setPoste(Poste.MECANICIEN_ATELIER);
            assertThat(salarie.peutConduire()).isFalse();
        }

        @Test
        @DisplayName("un changement de poste nul est refusé et l'ancien poste est conservé")
        void setPoste_nul_leveException() {
            Salarie salarie = salarieValide();

            assertThatThrownBy(() -> salarie.setPoste(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le poste du salarié est obligatoire");
            assertThat(salarie.getPoste()).isEqualTo(Poste.CHAUFFEUR_MECANICIEN);
        }

        @Test
        @DisplayName("la date d'embauche est facultative et modifiable")
        void dateEmbauche_facultative() {
            Salarie salarie = salarieValide();
            LocalDate date = LocalDate.of(2019, 3, 1);

            salarie.setDateEmbauche(date);
            assertThat(salarie.getDateEmbauche()).isEqualTo(date);

            salarie.setDateEmbauche(null);
            assertThat(salarie.getDateEmbauche()).isNull();
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux salariés de même matricule sont égaux")
        void equals_memeMatricule_egaux() {
            Salarie autre = new Salarie(MATRICULE, "Autre", "Nom", Poste.MECANICIEN_ATELIER);

            assertThat(salarieValide()).isEqualTo(autre);
            assertThat(salarieValide().hashCode()).isEqualTo(autre.hashCode());
        }

        @Test
        @DisplayName("deux salariés de matricules différents sont différents")
        void equals_matriculesDifferents_differents() {
            Salarie autre = new Salarie("S03", NOM, PRENOM, Poste.CHAUFFEUR_MECANICIEN);

            assertThat(salarieValide()).isNotEqualTo(autre);
            assertThat(salarieValide()).isNotEqualTo(null);
        }

        @Test
        @DisplayName("toString affiche le matricule, le nom et le poste")
        void toString_contientDonneesPrincipales() {
            assertThat(salarieValide().toString()).contains(MATRICULE, NOM, PRENOM, "CHAUFFEUR_MECANICIEN");
        }
    }

    @Test
    @DisplayName("les libellés du poste reprennent le dictionnaire")
    void poste_libelles() {
        assertThat(Poste.CHAUFFEUR_MECANICIEN.getLibelle()).isEqualTo("chauffeur-mécanicien");
        assertThat(Poste.MECANICIEN_ATELIER.getLibelle()).isEqualTo("mécanicien d'atelier");
    }
}

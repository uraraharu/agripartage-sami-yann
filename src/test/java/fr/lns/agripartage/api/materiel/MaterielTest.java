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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MaterielTest {

    private static final String NUM_INVENTAIRE = "MOI-01";
    private static final String DESIGNATION = "Moissonneuse";

    /** Matériel concret réservé aux tests : Materiel est abstraite (RG9). */
    private static final class MaterielDeTest extends Materiel {
        MaterielDeTest(String numInventaire, String designation, Categorie categorie, Personne responsable) {
            super(numInventaire, designation, categorie, responsable);
        }
    }

    private static Categorie categorie() {
        return new Categorie("Moissonneuse-batteuse", UniteFacturation.HECTARE);
    }

    private static Exploitation exploitation() {
        return new Exploitation("81234567800019", "GAEC des Trois Chênes", FormeJuridique.GAEC,
                LocalDate.of(2010, 1, 15), 10);
    }

    private static Personne responsable() {
        return new Personne("Peyrat", "Jean", exploitation());
    }

    private static Materiel materielValide() {
        return new MaterielDeTest(NUM_INVENTAIRE, DESIGNATION, categorie(), responsable());
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("un matériel valide conserve ses données et est disponible (RG12)")
        void creation_donneesValides_attributsRenseignes() {
            Categorie categorie = categorie();
            Personne responsable = responsable();

            Materiel materiel = new MaterielDeTest(NUM_INVENTAIRE, DESIGNATION, categorie, responsable);

            assertThat(materiel.getNumInventaire()).isEqualTo(NUM_INVENTAIRE);
            assertThat(materiel.getDesignation()).isEqualTo(DESIGNATION);
            assertThat(materiel.getCategorie()).isSameAs(categorie);
            assertThat(materiel.getResponsable()).isSameAs(responsable);
            assertThat(materiel.getEtat()).isEqualTo(EtatMateriel.DISPONIBLE);
            assertThat(materiel.getMarque()).isNull();
            assertThat(materiel.getModele()).isNull();
            assertThat(materiel.getDateAchat()).isNull();
            assertThat(materiel.getPrixAchat()).isNull();
        }

        @Test
        @DisplayName("une catégorie absente est refusée (RG8)")
        void creation_categorieNulle_leveException() {
            assertThatThrownBy(() -> new MaterielDeTest(NUM_INVENTAIRE, DESIGNATION, null, responsable()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La catégorie du matériel est obligatoire");
        }

        @Test
        @DisplayName("un responsable absent est refusé (RG14)")
        void creation_responsableNul_leveException() {
            assertThatThrownBy(() -> new MaterielDeTest(NUM_INVENTAIRE, DESIGNATION, categorie(), null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le responsable du matériel est obligatoire (RG14)");
        }
    }

    @Nested
    @DisplayName("Responsable (RG14)")
    class Responsable {

        @Test
        @DisplayName("le responsable peut être remplacé, et seul le nouveau est responsable")
        void setResponsable_valide_remplace() {
            Materiel materiel = materielValide();
            Personne ancien = materiel.getResponsable();
            Personne nouveau = new Personne("Peyrat", "Anne", exploitation());

            materiel.setResponsable(nouveau);

            assertThat(materiel.getResponsable()).isSameAs(nouveau);
            assertThat(materiel.estResponsable(nouveau)).isTrue();
            assertThat(materiel.estResponsable(ancien)).isFalse();
        }

        @Test
        @DisplayName("un responsable nul est refusé et laisse le responsable inchangé")
        void setResponsable_nul_leveException() {
            Materiel materiel = materielValide();
            Personne avant = materiel.getResponsable();

            assertThatThrownBy(() -> materiel.setResponsable(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le responsable du matériel est obligatoire (RG14)");
            assertThat(materiel.getResponsable()).isSameAs(avant);
        }

        @Test
        @DisplayName("une personne détachée de son exploitation ne peut pas être responsable")
        void setResponsable_personneSansExploitation_leveException() {
            Materiel materiel = materielValide();
            Personne avant = materiel.getResponsable();
            Exploitation exploitation = exploitation();
            Personne ancienMembre = new Personne("Mazaud", "Paul", exploitation);
            exploitation.retirerMembre(ancienMembre);

            assertThatThrownBy(() -> materiel.setResponsable(ancienMembre))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le responsable du matériel doit être une personne adhérente, "
                            + "rattachée à une exploitation (RG14)");
            assertThat(materiel.getResponsable()).isSameAs(avant);
        }

        @Test
        @DisplayName("une autre personne ou null n'est pas responsable")
        void estResponsable_autrePersonneOuNull_faux() {
            Materiel materiel = materielValide();

            assertThat(materiel.estResponsable(materiel.getResponsable())).isTrue();
            assertThat(materiel.estResponsable(responsable())).isFalse();
            assertThat(materiel.estResponsable(null)).isFalse();
        }

        @Test
        @DisplayName("une même personne peut être responsable de plusieurs matériels (0 à n)")
        void responsable_plusieursMateriels_accepte() {
            Personne responsable = responsable();

            Materiel moissonneuse = new MaterielDeTest("MOI-01", DESIGNATION, categorie(), responsable);
            Materiel tracteur = new MaterielDeTest("TRA-01", "Tracteur", categorie(), responsable);

            assertThat(moissonneuse.estResponsable(responsable)).isTrue();
            assertThat(tracteur.estResponsable(responsable)).isTrue();
        }
    }

    @Nested
    @DisplayName("Numéro d'inventaire (RG7)")
    class NumInventaire {

        @ParameterizedTest(name = "numéro accepté : {0}")
        @ValueSource(strings = {"MOI-01", "TRA-99", "ABC-00"})
        @DisplayName("un numéro au format XXX-NN est accepté")
        void creation_formatValide_accepte(String numero) {
            Materiel materiel = new MaterielDeTest(numero, DESIGNATION, categorie(), responsable());

            assertThat(materiel.getNumInventaire()).isEqualTo(numero);
        }

        @ParameterizedTest(name = "numéro refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"moi-01", "MO-01", "MOIS-01", "MOI-1", "MOI-001", "MOI01", "MOI_01", " MOI-01",
                "123-45", "MOI-AB"})
        @DisplayName("un numéro hors format est refusé")
        void creation_formatInvalide_leveException(String numero) {
            assertThatThrownBy(() -> new MaterielDeTest(numero, DESIGNATION, categorie(), responsable()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro d'inventaire doit respecter le format XXX-NN (ex. MOI-01) : " + numero);
        }
    }

    @Nested
    @DisplayName("Désignation")
    class Designation {

        @ParameterizedTest(name = "désignation refusée : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        @DisplayName("une désignation absente ou blanche est refusée")
        void creation_designationAbsente_leveException(String designation) {
            assertThatThrownBy(() -> new MaterielDeTest(NUM_INVENTAIRE, designation, categorie(), responsable()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La désignation du matériel est obligatoire");
        }

        @Test
        @DisplayName("les espaces autour de la désignation sont retirés")
        void creation_designationAvecEspaces_estNettoyee() {
            Materiel materiel = new MaterielDeTest(NUM_INVENTAIRE, "  Moissonneuse  ", categorie(), responsable());

            assertThat(materiel.getDesignation()).isEqualTo("Moissonneuse");
        }

        @Test
        @DisplayName("une désignation de 100 caractères est acceptée, 101 est refusée")
        void setDesignation_limiteLongueur() {
            Materiel materiel = materielValide();

            materiel.setDesignation("a".repeat(100));
            assertThat(materiel.getDesignation()).hasSize(100);

            assertThatThrownBy(() -> materiel.setDesignation("b".repeat(101)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La désignation du matériel ne doit pas dépasser 100 caractères");
            assertThat(materiel.getDesignation()).isEqualTo("a".repeat(100));
        }

        @Test
        @DisplayName("une modification refusée laisse la désignation inchangée")
        void setDesignation_blanche_inchangee() {
            Materiel materiel = materielValide();

            assertThatThrownBy(() -> materiel.setDesignation(" "))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(materiel.getDesignation()).isEqualTo(DESIGNATION);
        }
    }

    @Nested
    @DisplayName("Marque et modèle (facultatifs)")
    class MarqueModele {

        @Test
        @DisplayName("marque et modèle sont nettoyés, et effacés par null ou blanc")
        void setMarqueModele_nettoyesEtEffacables() {
            Materiel materiel = materielValide();

            materiel.setMarque("  New Holland ");
            materiel.setModele(" CX5.80 ");
            assertThat(materiel.getMarque()).isEqualTo("New Holland");
            assertThat(materiel.getModele()).isEqualTo("CX5.80");

            materiel.setMarque("  ");
            materiel.setModele(null);
            assertThat(materiel.getMarque()).isNull();
            assertThat(materiel.getModele()).isNull();
        }

        @Test
        @DisplayName("une marque ou un modèle de plus de 50 caractères est refusé")
        void setMarqueModele_tropLongs_leveException() {
            Materiel materiel = materielValide();

            assertThatThrownBy(() -> materiel.setMarque("a".repeat(51)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La marque ne doit pas dépasser 50 caractères");
            assertThatThrownBy(() -> materiel.setModele("a".repeat(51)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le modèle ne doit pas dépasser 50 caractères");
        }
    }

    @Nested
    @DisplayName("Achat")
    class Achat {

        @Test
        @DisplayName("la date d'achat est facultative")
        void setDateAchat_renseigneePuisEffacee() {
            Materiel materiel = materielValide();
            LocalDate date = LocalDate.of(2019, 6, 15);

            materiel.setDateAchat(date);
            assertThat(materiel.getDateAchat()).isEqualTo(date);

            materiel.setDateAchat(null);
            assertThat(materiel.getDateAchat()).isNull();
        }

        @ParameterizedTest(name = "prix accepté : {0}")
        @ValueSource(strings = {"0", "0.00", "185000", "185000.5", "99999999.99"})
        @DisplayName("un prix d'achat positif ou nul est accepté et mis à 2 décimales")
        void setPrixAchat_valide_accepte(String prix) {
            Materiel materiel = materielValide();

            materiel.setPrixAchat(new BigDecimal(prix));

            assertThat(materiel.getPrixAchat()).isEqualByComparingTo(prix);
            assertThat(materiel.getPrixAchat().scale()).isEqualTo(2);
        }

        @Test
        @DisplayName("un prix d'achat négatif est refusé et laisse le prix inchangé")
        void setPrixAchat_negatif_leveException() {
            Materiel materiel = materielValide();
            materiel.setPrixAchat(new BigDecimal("1000.00"));

            assertThatThrownBy(() -> materiel.setPrixAchat(new BigDecimal("-0.01")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix d'achat ne peut pas être négatif");
            assertThat(materiel.getPrixAchat()).isEqualByComparingTo("1000.00");
        }

        @Test
        @DisplayName("un prix d'achat avec plus de 2 décimales est refusé")
        void setPrixAchat_troisDecimales_leveException() {
            assertThatThrownBy(() -> materielValide().setPrixAchat(new BigDecimal("10.001")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix d'achat ne doit pas comporter plus de 2 décimales");
        }

        @Test
        @DisplayName("un prix d'achat trop grand pour DECIMAL(10,2) est refusé")
        void setPrixAchat_tropGrand_leveException() {
            assertThatThrownBy(() -> materielValide().setPrixAchat(new BigDecimal("100000000.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix d'achat ne doit pas dépasser 99999999.99");
        }

        @Test
        @DisplayName("null efface le prix d'achat")
        void setPrixAchat_null_efface() {
            Materiel materiel = materielValide();
            materiel.setPrixAchat(BigDecimal.TEN);

            materiel.setPrixAchat(null);

            assertThat(materiel.getPrixAchat()).isNull();
        }
    }

    @Nested
    @DisplayName("Catégorie (RG8)")
    class CategorieDuMateriel {

        @Test
        @DisplayName("la catégorie peut être changée")
        void setCategorie_valide_remplacee() {
            Materiel materiel = materielValide();
            Categorie autre = new Categorie("Tracteur 130 ch et plus", UniteFacturation.HEURE);

            materiel.setCategorie(autre);

            assertThat(materiel.getCategorie()).isSameAs(autre);
        }

        @Test
        @DisplayName("une catégorie nulle est refusée et laisse la catégorie inchangée")
        void setCategorie_nulle_leveException() {
            Materiel materiel = materielValide();
            Categorie avant = materiel.getCategorie();

            assertThatThrownBy(() -> materiel.setCategorie(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La catégorie du matériel est obligatoire");
            assertThat(materiel.getCategorie()).isSameAs(avant);
        }
    }

    @Nested
    @DisplayName("État (RG12, RG13)")
    class Etat {

        @ParameterizedTest(name = "passage à {0}")
        @EnumSource(EtatMateriel.class)
        @DisplayName("un matériel non réformé peut prendre n'importe quel état")
        void setEtat_depuisDisponible_accepte(EtatMateriel etat) {
            Materiel materiel = materielValide();

            materiel.setEtat(etat);

            assertThat(materiel.getEtat()).isEqualTo(etat);
        }

        @Test
        @DisplayName("un état nul est refusé")
        void setEtat_nul_leveException() {
            assertThatThrownBy(() -> materielValide().setEtat(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("L'état du matériel est obligatoire");
        }

        @ParameterizedTest(name = "réformé → {0} refusé")
        @EnumSource(value = EtatMateriel.class, names = "REFORME", mode = EnumSource.Mode.EXCLUDE)
        @DisplayName("la réforme est définitive")
        void setEtat_depuisReforme_leveException(EtatMateriel etat) {
            Materiel materiel = materielValide();
            materiel.setEtat(EtatMateriel.REFORME);

            assertThatThrownBy(() -> materiel.setEtat(etat))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel MOI-01 est réformé : son état ne peut plus changer (RG13)");
            assertThat(materiel.getEtat()).isEqualTo(EtatMateriel.REFORME);
        }

        @Test
        @DisplayName("seul l'état « disponible » rend le matériel disponible")
        void estDisponible_selonEtat() {
            Materiel materiel = materielValide();
            assertThat(materiel.estDisponible()).isTrue();

            materiel.setEtat(EtatMateriel.EN_PANNE);
            assertThat(materiel.estDisponible()).isFalse();
            assertThat(materiel.estReforme()).isFalse();
        }

        @ParameterizedTest(name = "{0} : utilisable")
        @EnumSource(value = EtatMateriel.class, names = "REFORME", mode = EnumSource.Mode.EXCLUDE)
        @DisplayName("un matériel non réformé est utilisable")
        void verifierUtilisable_nonReforme_neLevePas(EtatMateriel etat) {
            Materiel materiel = materielValide();
            materiel.setEtat(etat);

            materiel.verifierUtilisable();

            assertThat(materiel.estReforme()).isFalse();
        }

        @Test
        @DisplayName("un matériel réformé ne peut plus être réservé ni utilisé (RG13)")
        void verifierUtilisable_reforme_leveException() {
            Materiel materiel = materielValide();
            materiel.setEtat(EtatMateriel.REFORME);

            assertThat(materiel.estReforme()).isTrue();
            assertThatThrownBy(materiel::verifierUtilisable)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel MOI-01 est réformé : il ne peut plus être réservé ni utilisé (RG13)");
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux matériels de même numéro d'inventaire sont égaux")
        void equals_memeNumero_egaux() {
            Materiel a = new MaterielDeTest(NUM_INVENTAIRE, "Moissonneuse", categorie(), responsable());
            Materiel b = new MaterielDeTest(NUM_INVENTAIRE, "Autre désignation", categorie(), responsable());

            assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        }

        @Test
        @DisplayName("deux numéros différents donnent deux matériels différents")
        void equals_numerosDifferents_differents() {
            Materiel a = materielValide();
            Materiel b = new MaterielDeTest("TRA-01", DESIGNATION, categorie(), responsable());

            assertThat(a).isNotEqualTo(b).isNotEqualTo(null).isNotEqualTo("MOI-01");
        }

        @Test
        @DisplayName("toString n'affiche pas la catégorie")
        void toString_sansRelation() {
            assertThat(materielValide().toString())
                    .contains("MOI-01", DESIGNATION, "DISPONIBLE")
                    .doesNotContain("Categorie");
        }
    }
}

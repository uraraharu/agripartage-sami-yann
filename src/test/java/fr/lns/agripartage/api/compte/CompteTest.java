package fr.lns.agripartage.api.compte;

import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompteTest {

    static final String EMPREINTE = "$2a$10$" + "a".repeat(53);

    private final Salarie salarie = new Salarie("S01", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN);
    private final Personne personne = new Personne("Durand", "Anne", new Exploitation("81234567800019",
            "GAEC des Trois Chênes", FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));

    @Test
    @DisplayName("un compte a pour titulaire une personne ou un salarié, jamais les deux")
    void creer_unSeulTitulaire() {
        Compte dePersonne = new Compte("anne", EMPREINTE, personne);
        Compte deSalarie = new Compte("paul", EMPREINTE, salarie);

        assertThat(dePersonne.getPersonne()).isSameAs(personne);
        assertThat(dePersonne.getSalarie()).isNull();
        assertThat(dePersonne.getRole()).isEqualTo(Role.ADHERENT);
        assertThat(deSalarie.getSalarie()).isSameAs(salarie);
        assertThat(deSalarie.getPersonne()).isNull();
        assertThat(deSalarie.getRole()).isEqualTo(Role.MECANICIEN);
        assertThat(Compte.administration("admin", EMPREINTE).getRole()).isEqualTo(Role.ADMINISTRATEUR);
        assertThat(new Compte("claire", EMPREINTE, personne, Role.TRESORIERE).getRole())
                .isEqualTo(Role.TRESORIERE);
    }

    @Test
    @DisplayName("un titulaire absent est refusé")
    void creer_sansTitulaire_refuse() {
        assertThatThrownBy(() -> new Compte("anne", EMPREINTE, (Personne) null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Compte("paul", EMPREINTE, (Salarie) null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("l'identifiant est enregistré sans espaces autour et en minuscules")
    void creer_identifiantNormalise() {
        assertThat(new Compte("  Paul.Martin@Cuma.FR ", EMPREINTE, salarie).getIdentifiant())
                .isEqualTo("paul.martin@cuma.fr");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "ab", "avec espace", "accentué", "<script>"})
    @DisplayName("un identifiant absent, trop court ou mal formé est refusé")
    void creer_identifiantInvalide_refuse(String identifiant) {
        assertThatThrownBy(() -> new Compte(identifiant, EMPREINTE, salarie))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"mot-de-passe-en-clair", "$2a$10$trop-court"})
    @DisplayName("un mot de passe non haché est refusé, sans être repris dans le message")
    void creer_motDePasseEnClair_refuse(String empreinte) {
        assertThatThrownBy(() -> new Compte("paul", empreinte, salarie))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le mot de passe du compte doit être haché (BCrypt)");
    }

    @Test
    @DisplayName("changerMotDePasse : accepte une empreinte BCrypt et refuse le texte clair sans modifier le compte")
    void changerMotDePasse() {
        Compte compte = new Compte("paul", EMPREINTE, salarie);
        String autreEmpreinte = "$2a$10$" + "b".repeat(53);

        compte.changerMotDePasse(autreEmpreinte);
        assertThat(compte.getEmpreinteMotDePasse()).isEqualTo(autreEmpreinte);

        assertThatThrownBy(() -> compte.changerMotDePasse("en-clair"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le mot de passe du compte doit être haché (BCrypt)");
        assertThat(compte.getEmpreinteMotDePasse()).isEqualTo(autreEmpreinte);
    }

    @Test
    @DisplayName("égalité par identifiant ; toString ne montre pas l'empreinte")
    void egalite_et_toString() {
        Compte compte = new Compte("paul", EMPREINTE, salarie);

        assertThat(compte).isEqualTo(Compte.administration("PAUL", EMPREINTE)).isNotEqualTo("paul");
        assertThat(compte).hasSameHashCodeAs(Compte.administration("autre", EMPREINTE));
        assertThat(compte.toString()).contains("paul").doesNotContain(EMPREINTE);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"MECANICIEN", "ADMINISTRATEUR"})
    @DisplayName("compte d'une personne : rôle de salarié ou d'administration refusé")
    void personne_roleIncompatible_refuse(Role role) {
        assertThatThrownBy(() -> new Compte("claire", EMPREINTE, personne, role))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le rôle « " + role.getLibelle() + " » n'est pas possible pour un adhérent");
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "MECANICIEN", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("compte d'un salarié : tout autre rôle que mécanicien est refusé")
    void salarie_roleIncompatible_refuse(Role role) {
        assertThatThrownBy(() -> new Compte("paul", EMPREINTE, salarie, role))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le rôle « " + role.getLibelle() + " » n'est pas possible pour un salarié");
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADHERENT", "RESPONSABLE_MATERIEL", "TRESORIERE"})
    @DisplayName("compte d'une personne : rôles d'adhérent acceptés")
    void personne_roleCompatible_accepte(Role role) {
        assertThat(new Compte("claire", EMPREINTE, personne, role).getRole()).isEqualTo(role);
    }

    @Test
    @DisplayName("mot de passe provisoire : à la création et après réinitialisation, jusqu'au changement par le titulaire")
    void motDePasseProvisoire() {
        Compte compte = new Compte("paul", EMPREINTE, salarie);
        assertThat(compte.isMotDePasseProvisoire()).isTrue();

        compte.changerMotDePasse(EMPREINTE);
        assertThat(compte.isMotDePasseProvisoire()).isFalse();

        String nouvelle = "$2a$10$" + "b".repeat(53);
        compte.reinitialiserMotDePasse(nouvelle);
        assertThat(compte.isMotDePasseProvisoire()).isTrue();
        assertThat(compte.getEmpreinteMotDePasse()).isEqualTo(nouvelle);

        assertThat(Compte.administration("admin", EMPREINTE).isMotDePasseProvisoire()).isFalse();
    }

    @Test
    @DisplayName("réinitialisation avec un mot de passe non haché : refusée, compte inchangé")
    void reinitialiser_enClair_refuse() {
        Compte compte = new Compte("paul", EMPREINTE, salarie);
        compte.changerMotDePasse(EMPREINTE);

        assertThatThrownBy(() -> compte.reinitialiserMotDePasse("en-clair"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(compte.getEmpreinteMotDePasse()).isEqualTo(EMPREINTE);
        assertThat(compte.isMotDePasseProvisoire()).isFalse();
    }
}

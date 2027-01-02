package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class FormulaireCompteTest {

    private static FormulaireCompte formulaire(String titulaire) {
        FormulaireCompte f = new FormulaireCompte();
        f.setTitulaire(titulaire);
        f.setRole(Role.ADHERENT);
        f.setMotDePasse("tracteur-bleu-42");
        return f;
    }

    @Test
    @DisplayName("titulaire « personne:3 » : seul l'identifiant de la personne est envoyé")
    void versCreation_personne() {
        assertThat(formulaire("personne:3").versCreation())
                .isEqualTo(new CreationCompte("tracteur-bleu-42", 3, null, Role.ADHERENT));
    }

    @Test
    @DisplayName("titulaire « salarie:S02 » : seul le matricule est envoyé")
    void versCreation_salarie() {
        assertThat(formulaire("salarie:S02").versCreation())
                .isEqualTo(new CreationCompte("tracteur-bleu-42", null, "S02", Role.ADHERENT));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "personne:", "personne:abc", "personne:99999999999", "salarie:", "autre:3"})
    @DisplayName("titulaire absent ou illisible : aucun titulaire envoyé, l'API refusera")
    void versCreation_titulaireIllisible(String titulaire) {
        CreationCompte creation = formulaire(titulaire).versCreation();

        assertThat(creation.idPersonne()).isNull();
        assertThat(creation.matriculeSalarie()).isNull();
    }

    @Test
    @DisplayName("le mot de passe n'apparaît jamais dans toString")
    void toString_sansMotDePasse() {
        assertThat(formulaire("salarie:S02").versCreation().toString())
                .contains("S02").doesNotContain("tracteur-bleu-42");
    }
}

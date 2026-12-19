package fr.lns.agripartage.web.facture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class GenerationFactureFormulaireTest {

    @Test
    @DisplayName("Exploitation et mois renseignés : rien ne manque (la date d'émission est facultative)")
    void champObligatoireManquant_complet_vide() {
        GenerationFactureFormulaire formulaire = new GenerationFactureFormulaire();
        formulaire.setSiret("81234567800019");
        formulaire.setMois(YearMonth.of(2026, 8));

        assertThat(formulaire.champObligatoireManquant()).isEmpty();
    }

    @Test
    @DisplayName("Exploitation absente ou blanche : signalée en premier")
    void champObligatoireManquant_sansExploitation() {
        GenerationFactureFormulaire formulaire = new GenerationFactureFormulaire();
        assertThat(formulaire.champObligatoireManquant())
                .contains(GenerationFactureFormulaire.MESSAGE_EXPLOITATION_ABSENTE);

        formulaire.setSiret("  ");
        formulaire.setMois(YearMonth.of(2026, 8));
        assertThat(formulaire.champObligatoireManquant())
                .contains(GenerationFactureFormulaire.MESSAGE_EXPLOITATION_ABSENTE);
    }

    @Test
    @DisplayName("Mois absent : signalé")
    void champObligatoireManquant_sansMois() {
        GenerationFactureFormulaire formulaire = new GenerationFactureFormulaire();
        formulaire.setSiret("81234567800019");

        assertThat(formulaire.champObligatoireManquant()).contains(GenerationFactureFormulaire.MESSAGE_MOIS_ABSENT);
    }
}

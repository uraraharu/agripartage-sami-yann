package fr.lns.agripartage.web.facture;

import fr.lns.agripartage.api.facture.StatutFacture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static fr.lns.agripartage.web.facture.DonneesFacture.SIRET_GAEC;
import static fr.lns.agripartage.web.facture.DonneesFacture.facture;
import static org.assertj.core.api.Assertions.assertThat;

class LigneFactureTest {

    /** Échéance des factures de test : 05/10/2026. */
    private static final LocalDate LENDEMAIN_ECHEANCE = LocalDate.of(2026, 10, 6);

    @Test
    @DisplayName("Facture en retard : jours écoulés depuis l'échéance")
    void joursRetard_factureEnRetard() {
        assertThat(LigneFacture.joursRetard(facture("2026-0001", SIRET_GAEC, StatutFacture.EN_RETARD),
                LocalDate.of(2026, 10, 17))).isEqualTo(12);
        assertThat(LigneFacture.joursRetard(facture("2026-0001", SIRET_GAEC, StatutFacture.EN_RETARD),
                LENDEMAIN_ECHEANCE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Facture émise ou payée : 0 jour de retard, même après l'échéance")
    void joursRetard_pasEnRetard_zero() {
        assertThat(LigneFacture.joursRetard(facture("2026-0001", SIRET_GAEC, StatutFacture.EMISE),
                LENDEMAIN_ECHEANCE)).isZero();
        assertThat(LigneFacture.joursRetard(facture("2026-0001", SIRET_GAEC, StatutFacture.PAYEE),
                LENDEMAIN_ECHEANCE)).isZero();
    }

    @Test
    @DisplayName("Raison sociale de l'exploitation, ou SIRET si l'exploitation est inconnue")
    void depuis_raisonSociale() {
        var facture = facture("2026-0001", SIRET_GAEC, StatutFacture.EMISE);

        assertThat(LigneFacture.depuis(facture, Map.of(SIRET_GAEC, "GAEC des Trois Chênes"), LENDEMAIN_ECHEANCE)
                .raisonSociale()).isEqualTo("GAEC des Trois Chênes");
        assertThat(LigneFacture.depuis(facture, Map.of(), LENDEMAIN_ECHEANCE).raisonSociale()).isEqualTo(SIRET_GAEC);
    }
}

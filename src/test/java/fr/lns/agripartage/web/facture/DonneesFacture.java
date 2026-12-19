package fr.lns.agripartage.web.facture;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
import fr.lns.agripartage.api.exploitation.ExploitationDTO;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.facture.FactureDTO;
import fr.lns.agripartage.api.facture.StatutFacture;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Données des documents du sujet (facture 2026-0214 du GAEC des Trois Chênes), telles que l'API les renvoie. */
final class DonneesFacture {

    static final String SIRET_GAEC = "81234567800019";
    static final String SIRET_EARL = "82345678900021";

    private DonneesFacture() {
    }

    static FactureDTO facture2026_0214(StatutFacture statut, LocalDate datePaiement) {
        return new FactureDTO("2026-0214", LocalDate.of(2026, 9, 5), YearMonth.of(2026, 8), SIRET_GAEC,
                List.of("0398", "0412"), new BigDecimal("20.00"), LocalDate.of(2026, 10, 5), statut, datePaiement,
                new BigDecimal("2954.50"), new BigDecimal("150.00"), new BigDecimal("3104.50"),
                new BigDecimal("620.90"), new BigDecimal("3725.40"));
    }

    static FactureDTO facture(String numFacture, String siret, StatutFacture statut) {
        return new FactureDTO(numFacture, LocalDate.of(2026, 9, 5), YearMonth.of(2026, 8), siret,
                List.of(), new BigDecimal("20.00"), LocalDate.of(2026, 10, 5), statut, null,
                new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("100.00"),
                new BigDecimal("20.00"), new BigDecimal("120.00"));
    }

    static ExploitationDTO gaec() {
        return new ExploitationDTO(SIRET_GAEC, "GAEC des Trois Chênes", FormeJuridique.GAEC,
                "Lieu-dit Les Chênes, 87000 Limoges", LocalDate.of(2015, 3, 1), 12);
    }

    static ExploitationDTO earl() {
        return new ExploitationDTO(SIRET_EARL, "EARL du Moulin", FormeJuridique.EARL,
                "Route du Moulin, 87100 Limoges", LocalDate.of(2018, 1, 15), 6);
    }

    static BonTravailDTO bon0412() {
        return new BonTravailDTO("0412", LocalDate.of(2026, 8, 14), new BigDecimal("18.50"), "Saint-Yrieix",
                null, null, null, "MOI-01", 1, null, null, null, null, new BigDecimal("2553.00"), "2026-0214");
    }

    static BonTravailDTO bon0398() {
        return new BonTravailDTO("0398", LocalDate.of(2026, 8, 3), new BigDecimal("3.00"), "Limoges",
                null, null, null, "TEL-02", 1, null, "S01", new BigDecimal("3.00"), new BigDecimal("3.00"),
                new BigDecimal("401.50"), "2026-0214");
    }
}

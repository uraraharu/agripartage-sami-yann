package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Représentation d'une facture échangée par l'API, en entrée comme en sortie.
 * <p>
 * En création, seuls {@code numFacture}, {@code siretExploitation}, {@code moisFacture}, {@code numBons} et
 * {@code dateEmission} sont lus ; si {@code dateEmission} est absente, la date du jour est utilisée.
 * Les autres champs (taux de TVA, échéance, statut, paiement, totaux) sont gérés par l'entité : renseignés en
 * sortie, ignorés en entrée. Le paiement s'enregistre par {@code PUT /api/factures/{numFacture}/paiement}.
 */
public record FactureDTO(
        String numFacture,
        LocalDate dateEmission,
        YearMonth moisFacture,
        String siretExploitation,
        List<String> numBons,
        BigDecimal tauxTva,
        LocalDate dateEcheance,
        StatutFacture statut,
        LocalDate datePaiement,
        BigDecimal totalBonsHT,
        BigDecimal totalFranchises,
        BigDecimal totalHT,
        BigDecimal montantTva,
        BigDecimal totalTTC) {

    /** @param aujourdhui date de référence du statut (RG50) */
    public static FactureDTO depuis(Facture facture, LocalDate aujourdhui) {
        return new FactureDTO(
                facture.getNumFacture(),
                facture.getDateEmission(),
                facture.getMoisFacture(),
                facture.getExploitation().getSiret(),
                facture.getBons().stream().map(BonTravail::getNumBon).sorted().toList(),
                facture.getTauxTva(),
                facture.dateEcheance(),
                facture.statutAu(aujourdhui),
                facture.getDatePaiement(),
                facture.totalBonsHT(),
                facture.totalFranchises(),
                facture.totalHT(),
                facture.montantTva(),
                facture.totalTTC());
    }
}

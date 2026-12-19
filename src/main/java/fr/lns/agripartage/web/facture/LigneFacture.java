package fr.lns.agripartage.web.facture;

import fr.lns.agripartage.api.facture.FactureDTO;
import fr.lns.agripartage.api.facture.StatutFacture;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Ligne affichée dans la liste des factures : la facture, la raison sociale de l'exploitation et, pour une
 * facture en retard (RG50, statut calculé par l'API), le nombre de jours écoulés depuis l'échéance.
 *
 * @param joursRetard 0 si la facture n'est pas en retard
 */
public record LigneFacture(FactureDTO facture, String raisonSociale, long joursRetard) {

    public static LigneFacture depuis(FactureDTO facture, Map<String, String> raisonsSociales, LocalDate aujourdhui) {
        String raisonSociale = raisonsSociales.getOrDefault(facture.siretExploitation(), facture.siretExploitation());
        return new LigneFacture(facture, raisonSociale, joursRetard(facture, aujourdhui));
    }

    /** Jours écoulés depuis l'échéance pour une facture en retard, 0 sinon. */
    static long joursRetard(FactureDTO facture, LocalDate aujourdhui) {
        if (facture.statut() != StatutFacture.EN_RETARD || facture.dateEcheance() == null) {
            return 0;
        }
        return Math.max(0, ChronoUnit.DAYS.between(facture.dateEcheance(), aujourdhui));
    }
}

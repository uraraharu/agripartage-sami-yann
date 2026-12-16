package fr.lns.agripartage.intervention;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Représentation d'une intervention d'atelier échangée par l'API, en entrée comme en sortie.
 * <p>
 * {@code coutMainOeuvre} est calculé par l'entité : renseigné en sortie (null si le taux horaire du salarié
 * manque pour l'année de l'intervention), ignoré en entrée.
 * En modification, le numéro de fiche de l'URL fait foi et le matériel est figé.
 */
public record InterventionDTO(
        String numFicheAtelier,
        LocalDate dateIntervention,
        TypeIntervention type,
        BigDecimal dureeHeures,
        String description,
        String numInventaireMateriel,
        String matriculeSalarie,
        String numBonTravail,
        BigDecimal montantFranchise,
        BigDecimal coutMainOeuvre) {

    public static InterventionDTO depuis(Intervention intervention) {
        return new InterventionDTO(
                intervention.getNumFicheAtelier(),
                intervention.getDateIntervention(),
                intervention.getType(),
                intervention.getDureeHeures(),
                intervention.getDescription(),
                intervention.getMateriel().getNumInventaire(),
                intervention.getSalarie().getMatricule(),
                intervention.getBonTravail() != null ? intervention.getBonTravail().getNumBon() : null,
                intervention.getMontantFranchise(),
                intervention.coutMainOeuvreCalculable() ? intervention.coutMainOeuvre() : null);
    }
}

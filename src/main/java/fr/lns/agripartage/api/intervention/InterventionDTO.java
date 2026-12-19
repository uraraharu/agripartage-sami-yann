package fr.lns.agripartage.api.intervention;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Représentation d'une intervention d'atelier échangée par l'API, en entrée comme en sortie.
 * <p>
 * {@code coutPieces}, {@code coutMainOeuvre} et {@code coutTotal} sont calculés par l'entité :
 * renseignés en sortie ({@code coutMainOeuvre} et {@code coutTotal} valent null si le taux horaire du salarié
 * manque pour l'année de l'intervention), ignorés en entrée.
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
        BigDecimal coutPieces,
        BigDecimal coutMainOeuvre,
        BigDecimal coutTotal) {

    public static InterventionDTO depuis(Intervention intervention) {
        BigDecimal pieces = intervention.coutPieces();
        BigDecimal mainOeuvre = intervention.coutMainOeuvreCalculable() ? intervention.coutMainOeuvre() : null;
        BigDecimal total = mainOeuvre != null ? pieces.add(mainOeuvre) : null;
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
                pieces,
                mainOeuvre,
                total);
    }
}

package fr.lns.agripartage.api.bontravail;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Représentation d'un bon de travail échangée par l'API, en entrée comme en sortie.
 * <p>
 * {@code heuresMoteur}, {@code montantHT} et {@code numFacture} sont gérés par l'entité : renseignés en sortie,
 * ignorés en entrée ({@code numFacture} null tant que le bon n'est pas facturé ; un bon se facture par la facture).
 * {@code montantHT} vaut null tant que le tarif de la catégorie (ou le taux du chauffeur) manque pour l'année du bon.
 * En modification, le numéro de bon de l'URL fait foi ; le matériel et la personne qui a rempli le bon sont figés.
 * Sans {@code matriculeChauffeur}, {@code heuresChauffeur} doit être absent (RG33).
 */
public record BonTravailDTO(
        String numBon,
        LocalDate dateBon,
        BigDecimal quantiteRealisee,
        String communeTravail,
        String observations,
        BigDecimal compteurDepart,
        BigDecimal compteurRetour,
        String numInventaireMateriel,
        Integer idRedacteur,
        String numReservation,
        String matriculeChauffeur,
        BigDecimal heuresChauffeur,
        BigDecimal heuresMoteur,
        BigDecimal montantHT,
        String numFacture) {

    public static BonTravailDTO depuis(BonTravail bon) {
        return new BonTravailDTO(
                bon.getNumBon(),
                bon.getDateBon(),
                bon.getQuantiteRealisee(),
                bon.getCommuneTravail(),
                bon.getObservations(),
                bon.getCompteurDepart(),
                bon.getCompteurRetour(),
                bon.getMateriel().getNumInventaire(),
                bon.getRedacteur().getId(),
                bon.getReservation() != null ? bon.getReservation().getNumReservation() : null,
                bon.getChauffeur() != null ? bon.getChauffeur().getMatricule() : null,
                bon.getHeuresChauffeur(),
                bon.heuresMoteur(),
                bon.montantCalculable() ? bon.montantHT() : null,
                bon.getFacture() != null ? bon.getFacture().getNumFacture() : null);
    }
}

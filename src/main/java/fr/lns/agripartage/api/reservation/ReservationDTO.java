package fr.lns.agripartage.api.reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représentation d'une réservation échangée par l'API, en entrée comme en sortie.
 * <p>
 * {@code statut} et {@code dureeHeures} sont gérés par l'entité : renseignés en sortie, ignorés en création.
 * En création, si {@code dateDemande} est absente, la date/heure courante est enregistrée (RG22).
 * En modification, le numéro de réservation de l'URL fait foi ; le matériel, le demandeur et la date de
 * demande sont figés ; les changements d'état passent par {@code /confirmer} et {@code /annuler}.
 */
public record ReservationDTO(
        String numReservation,
        LocalDateTime dateDemande,
        LocalDateTime debut,
        LocalDateTime fin,
        EtatReservation statut,
        String numInventaireMateriel,
        Integer idDemandeur,
        BigDecimal dureeHeures) {

    public static ReservationDTO depuis(Reservation reservation) {
        return new ReservationDTO(
                reservation.getNumReservation(),
                reservation.getDateDemande(),
                reservation.getDebut(),
                reservation.getFin(),
                reservation.getStatut(),
                reservation.getMateriel().getNumInventaire(),
                reservation.getDemandeur().getId(),
                reservation.dureeHeures());
    }
}

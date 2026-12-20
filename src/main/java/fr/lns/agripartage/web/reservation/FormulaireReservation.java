package fr.lns.agripartage.web.reservation;

import fr.lns.agripartage.api.reservation.ReservationDTO;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/** Modèle de formulaire Thymeleaf pour la demande et la modification d'une réservation. */
public class FormulaireReservation {

    private String numReservation;
    private String numInventaireMateriel;
    private Integer idDemandeur;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime debut;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fin;

    public static FormulaireReservation depuis(ReservationDTO dto) {
        FormulaireReservation formulaire = new FormulaireReservation();
        formulaire.setNumReservation(dto.numReservation());
        formulaire.setNumInventaireMateriel(dto.numInventaireMateriel());
        formulaire.setIdDemandeur(dto.idDemandeur());
        formulaire.setDebut(dto.debut());
        formulaire.setFin(dto.fin());
        return formulaire;
    }

    public ReservationDTO versDto() {
        return new ReservationDTO(
                numReservation,
                null,
                debut,
                fin,
                null,
                numInventaireMateriel,
                idDemandeur,
                null);
    }

    public String getNumReservation() {
        return numReservation;
    }

    public void setNumReservation(String numReservation) {
        this.numReservation = numReservation;
    }

    public String getNumInventaireMateriel() {
        return numInventaireMateriel;
    }

    public void setNumInventaireMateriel(String numInventaireMateriel) {
        this.numInventaireMateriel = numInventaireMateriel;
    }

    public Integer getIdDemandeur() {
        return idDemandeur;
    }

    public void setIdDemandeur(Integer idDemandeur) {
        this.idDemandeur = idDemandeur;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public void setDebut(LocalDateTime debut) {
        this.debut = debut;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public void setFin(LocalDateTime fin) {
        this.fin = fin;
    }
}

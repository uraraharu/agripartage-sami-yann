package fr.lns.agripartage.web.facture;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Saisie du formulaire « Enregistrer le paiement ». La date est obligatoire (RG52) ; sa cohérence avec
 * la facture (pas avant l'émission, facture pas déjà payée) est contrôlée par l'API.
 */
public class PaiementFormulaire {

    static final String MESSAGE_DATE_ABSENTE = "Indiquez la date de paiement";

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datePaiement;

    public PaiementFormulaire() {
    }

    public PaiementFormulaire(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }
}

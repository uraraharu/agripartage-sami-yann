package fr.lns.agripartage.api.reservation;

/** Statut d'une réservation de matériel (RG23). */
public enum EtatReservation {

    DEMANDEE("demandée"),
    CONFIRMEE("confirmée"),
    ANNULEE("annulée");

    private final String libelle;

    EtatReservation(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}

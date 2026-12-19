package fr.lns.agripartage.api.facture;

/** Statut d'une facture (RG50) : émise, payée, ou en retard (non payée après l'échéance). */
public enum StatutFacture {

    EMISE("émise"),
    PAYEE("payée"),
    EN_RETARD("en retard");

    private final String libelle;

    StatutFacture(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}

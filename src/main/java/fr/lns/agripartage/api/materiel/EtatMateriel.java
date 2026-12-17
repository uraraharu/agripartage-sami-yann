package fr.lns.agripartage.api.materiel;

/** État d'un matériel de la CUMA (RG12). */
public enum EtatMateriel {

    DISPONIBLE("disponible"),
    EN_PANNE("en panne"),
    EN_REVISION("en révision"),
    /** RG13 : état définitif, le matériel ne peut plus être réservé ni utilisé. */
    REFORME("réformé");

    private final String libelle;

    EtatMateriel(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}

package fr.lns.agripartage.api.intervention;

/** Nature d'une intervention d'atelier sur un matériel (RG39). */
public enum TypeIntervention {

    ENTRETIEN_PREVENTIF("entretien préventif"),
    REPARATION_PANNE("réparation de panne"),
    /** RG40, RG41 : rattachée obligatoirement au bon de travail et assortie d'une franchise. */
    REPARATION_CASSE("réparation après casse");

    private final String libelle;

    TypeIntervention(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}

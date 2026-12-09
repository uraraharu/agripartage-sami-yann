package fr.lns.agripartage.model.enums;

/** Poste occupé par un salarié de la CUMA (RG36, RG37). */
public enum Poste {

    CHAUFFEUR_MECANICIEN("chauffeur-mécanicien"),
    MECANICIEN_ATELIER("mécanicien d'atelier");

    private final String libelle;

    Poste(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}

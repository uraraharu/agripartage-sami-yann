package fr.lns.agripartage.model.enums;

/** Forme juridique d'une exploitation adhérente (RG2). */
public enum FormeJuridique {

    INDIVIDUELLE("Individuelle"),
    GAEC("GAEC"),
    EARL("EARL"),
    SCEA("SCEA");

    private final String libelle;

    FormeJuridique(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}

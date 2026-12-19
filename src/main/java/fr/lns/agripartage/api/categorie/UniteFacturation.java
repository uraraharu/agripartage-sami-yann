package fr.lns.agripartage.api.categorie;

/** Unité de facturation d'une catégorie de matériel (RG17). */
public enum UniteFacturation {

    HEURE("heure"),
    HECTARE("hectare"),
    JOUR("jour");

    private final String libelle;

    UniteFacturation(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}

package fr.lns.agripartage.api.materiel;

/** Famille d'un matériel (RG9) : automoteur ou outil attelé, jamais les deux. Fixée à la création. */
public enum TypeMateriel {

    AUTOMOTEUR("automoteur"),
    OUTIL_ATTELE("outil attelé");

    private final String libelle;

    TypeMateriel(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Famille d'un matériel existant. */
    public static TypeMateriel de(Materiel materiel) {
        return materiel.estAutomoteur() ? AUTOMOTEUR : OUTIL_ATTELE;
    }
}

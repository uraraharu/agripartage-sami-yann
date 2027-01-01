package fr.lns.agripartage.api.compte;

/**
 * Rôles applicatifs d'AgriPartage (tâche S2) : déterminent l'accès aux écrans et à l'API REST.
 */
public enum Role {

    ADHERENT("adhérent"),
    RESPONSABLE_MATERIEL("responsable de matériel"),
    TRESORIERE("trésorière"),
    MECANICIEN("mécanicien"),
    ADMINISTRATEUR("administrateur");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Nom d'autorité Spring Security ({@code ROLE_<NOM>}). */
    public String autorite() {
        return "ROLE_" + name();
    }
}

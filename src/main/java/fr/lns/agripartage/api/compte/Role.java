package fr.lns.agripartage.api.compte;

import java.util.List;

/**
 * Rôles applicatifs d'AgriPartage (tâche S2) : déterminent l'accès aux écrans et à l'API REST.
 * Le rôle dépend du titulaire du compte : un adhérent ne peut pas être mécanicien, un salarié ne peut être que cela.
 * Le rôle administrateur est réservé au compte d'administration, sans titulaire.
 */
public enum Role {

    ADHERENT("adhérent"),
    RESPONSABLE_MATERIEL("responsable de matériel"),
    TRESORIERE("trésorière"),
    MECANICIEN("mécanicien"),
    ADMINISTRATEUR("administrateur");

    private static final List<Role> ROLES_PERSONNE = List.of(ADHERENT, RESPONSABLE_MATERIEL, TRESORIERE);
    private static final List<Role> ROLES_SALARIE = List.of(MECANICIEN);

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    /** Rôles possibles pour le compte d'une personne adhérente, le rôle par défaut en premier. */
    public static List<Role> pourPersonne() {
        return ROLES_PERSONNE;
    }

    /** Rôles possibles pour le compte d'un salarié, le rôle par défaut en premier. */
    public static List<Role> pourSalarie() {
        return ROLES_SALARIE;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Nom d'autorité Spring Security ({@code ROLE_<NOM>}). */
    public String autorite() {
        return "ROLE_" + name();
    }
}

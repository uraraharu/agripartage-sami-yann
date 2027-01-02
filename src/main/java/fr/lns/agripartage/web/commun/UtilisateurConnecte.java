package fr.lns.agripartage.web.commun;

import fr.lns.agripartage.api.compte.Role;
import org.springframework.security.core.AuthenticatedPrincipal;

import java.io.Serializable;

/**
 * Utilisateur de la session du navigateur, avec son rôle et le jeton à transmettre à l'API.
 *
 * @param identifiant      identifiant du compte
 * @param idPersonne       titulaire du compte, si c'est une personne
 * @param matriculeSalarie titulaire du compte, si c'est un salarié
 * @param role             rôle applicatif du compte
 * @param jeton            jeton délivré par l'API à la connexion
 * @param motDePasseProvisoire vrai tant que le mot de passe choisi par l'administrateur n'a pas été changé
 */
public record UtilisateurConnecte(String identifiant,
                                  Integer idPersonne,
                                  String matriculeSalarie,
                                  Role role,
                                  String jeton,
                                  boolean motDePasseProvisoire)
        implements AuthenticatedPrincipal, Serializable {

    public UtilisateurConnecte(String identifiant, Integer idPersonne, String matriculeSalarie, String jeton) {
        this(identifiant, idPersonne, matriculeSalarie, null, jeton);
    }

    public UtilisateurConnecte(String identifiant, Integer idPersonne, String matriculeSalarie, Role role,
                               String jeton) {
        this(identifiant, idPersonne, matriculeSalarie, role, jeton, false);
    }

    /** Même utilisateur, après avoir choisi son propre mot de passe. */
    public UtilisateurConnecte avecMotDePasseChoisi() {
        return new UtilisateurConnecte(identifiant, idPersonne, matriculeSalarie, role, jeton, false);
    }

    @Override
    public String getName() {
        return identifiant;
    }

    /** Sans le jeton : il vaut un mot de passe jusqu'à son expiration. */
    @Override
    public String toString() {
        return "UtilisateurConnecte[identifiant=" + identifiant + ", role=" + role + "]";
    }
}

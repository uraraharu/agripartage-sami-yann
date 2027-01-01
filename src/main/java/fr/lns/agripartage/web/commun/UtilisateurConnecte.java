package fr.lns.agripartage.web.commun;

import org.springframework.security.core.AuthenticatedPrincipal;

import java.io.Serializable;

/**
 * Utilisateur de la session du navigateur, avec le jeton à transmettre à l'API.
 *
 * @param identifiant      identifiant du compte
 * @param idPersonne       titulaire du compte, si c'est une personne
 * @param matriculeSalarie titulaire du compte, si c'est un salarié
 * @param jeton            jeton délivré par l'API à la connexion
 */
public record UtilisateurConnecte(String identifiant, Integer idPersonne, String matriculeSalarie, String jeton)
        implements AuthenticatedPrincipal, Serializable {

    @Override
    public String getName() {
        return identifiant;
    }

    /** Sans le jeton : il vaut un mot de passe jusqu'à son expiration. */
    @Override
    public String toString() {
        return "UtilisateurConnecte[identifiant=" + identifiant + "]";
    }
}

package fr.lns.agripartage.api.connexion;

import fr.lns.agripartage.api.compte.Role;

/**
 * Réponse à une connexion réussie.
 *
 * @param jeton            à envoyer dans l'en-tête {@code Authorization: Bearer …} de chaque appel
 * @param identifiant      identifiant du compte
 * @param idPersonne       titulaire du compte, si c'est une personne
 * @param matriculeSalarie titulaire du compte, si c'est un salarié
 * @param role             rôle du compte
 * @param motDePasseProvisoire vrai si le titulaire doit changer son mot de passe
 */
public record JetonDTO(String jeton, String identifiant, Integer idPersonne, String matriculeSalarie, Role role,
                       boolean motDePasseProvisoire) {

    public JetonDTO(String jeton, String identifiant, Integer idPersonne, String matriculeSalarie, Role role) {
        this(jeton, identifiant, idPersonne, matriculeSalarie, role, false);
    }

    public JetonDTO(String jeton, String identifiant, Integer idPersonne, String matriculeSalarie) {
        this(jeton, identifiant, idPersonne, matriculeSalarie, null);
    }

    /** Sans le jeton : il vaut un mot de passe jusqu'à son expiration. */
    @Override
    public String toString() {
        return "JetonDTO[identifiant=" + identifiant + ", role=" + role + "]";
    }
}

package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.Role;

/**
 * Corps de {@code POST /api/comptes}. {@code CompteDTO} ne convient pas à l'envoi : son mot de passe est en
 * écriture seule, il serait donc retiré du JSON. L'identifiant est généré par l'API.
 */
public record CreationCompte(
        String motDePasse,
        Integer idPersonne,
        String matriculeSalarie,
        Role role) {

    /** Sans le mot de passe, pour qu'il n'arrive jamais dans un journal. */
    @Override
    public String toString() {
        return "CreationCompte[idPersonne=" + idPersonne
                + ", matriculeSalarie=" + matriculeSalarie + ", role=" + role + "]";
    }
}

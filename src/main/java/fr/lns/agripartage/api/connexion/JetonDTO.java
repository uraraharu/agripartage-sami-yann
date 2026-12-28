package fr.lns.agripartage.api.connexion;

/**
 * Réponse à une connexion réussie.
 *
 * @param jeton            à envoyer dans l'en-tête {@code Authorization: Bearer …} de chaque appel
 * @param identifiant      identifiant du compte
 * @param idPersonne       titulaire du compte, si c'est une personne
 * @param matriculeSalarie titulaire du compte, si c'est un salarié
 */
public record JetonDTO(String jeton, String identifiant, Integer idPersonne, String matriculeSalarie) {

    /** Sans le jeton : il vaut un mot de passe jusqu'à son expiration. */
    @Override
    public String toString() {
        return "JetonDTO[identifiant=" + identifiant + "]";
    }
}

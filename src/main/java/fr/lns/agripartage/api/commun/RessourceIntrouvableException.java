package fr.lns.agripartage.api.commun;

/**
 * Levée par un service quand la ressource demandée par son identifiant n'existe pas.
 * Traduite en réponse HTTP 404 par {@link GestionnaireErreurs}.
 */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}

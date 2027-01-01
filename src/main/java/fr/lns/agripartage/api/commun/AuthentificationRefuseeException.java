package fr.lns.agripartage.api.commun;

/**
 * Identifiant ou mot de passe refusé. Le message ne dit jamais lequel des deux est faux.
 * Traduite en réponse HTTP 401 par {@link GestionnaireErreurs}.
 */
public class AuthentificationRefuseeException extends RuntimeException {

    public AuthentificationRefuseeException(String message) {
        super(message);
    }
}

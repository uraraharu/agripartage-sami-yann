package fr.lns.agripartage.web.commun;

/**
 * L'API a répondu 401 : mot de passe refusé à la connexion, ou jeton expiré ensuite.
 * Distincte de {@link ErreurApiException}, que les formulaires attrapent pour se réafficher :
 * ici il faut se reconnecter.
 */
public class NonAuthentifieException extends RuntimeException {

    public NonAuthentifieException(String message) {
        super(message);
    }
}

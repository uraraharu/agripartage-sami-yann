package fr.lns.agripartage.web.commun;

/**
 * Réponse en erreur de l'API REST, traduite pour la couche web.
 * Le message est destiné à l'utilisateur : c'est celui de l'{@code ErreurReponse} de l'API pour une
 * erreur 4xx (400, 404, 409), et un message générique sans détail technique pour une erreur 5xx.
 */
public class ErreurApiException extends RuntimeException {

    private static final int PREMIER_STATUT_ERREUR = 400;
    private static final int DERNIER_STATUT_ERREUR = 599;

    private final int statut;

    public ErreurApiException(int statut, String message) {
        super(verifierMessage(message));
        if (statut < PREMIER_STATUT_ERREUR || statut > DERNIER_STATUT_ERREUR) {
            throw new IllegalArgumentException("Le statut d'une erreur de l'API doit être compris entre "
                    + PREMIER_STATUT_ERREUR + " et " + DERNIER_STATUT_ERREUR + " : " + statut);
        }
        this.statut = statut;
    }

    private static String verifierMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Le message d'une erreur de l'API doit être renseigné");
        }
        return message;
    }

    /** Statut HTTP renvoyé par l'API. */
    public int getStatut() {
        return statut;
    }

    /** Vrai pour une erreur due à la requête (4xx) : donnée invalide, ressource introuvable, conflit. */
    public boolean estErreurClient() {
        return statut < 500;
    }
}

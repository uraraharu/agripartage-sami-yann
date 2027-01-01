package fr.lns.agripartage.api.commun;

/** Exception levée lorsqu'un utilisateur connecté n'a pas les droits métier sur la ressource demandée (HTTP 403). */
public class AccesRefuseException extends RuntimeException {

    public AccesRefuseException(String message) {
        super(message);
    }
}

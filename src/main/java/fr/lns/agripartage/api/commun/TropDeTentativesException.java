package fr.lns.agripartage.api.commun;

/** Levée lorsqu'un client dépasse le nombre d'essais autorisés (traduite en HTTP 429). */
public class TropDeTentativesException extends RuntimeException {

    private final long delaiSecondes;

    public TropDeTentativesException(String message, long delaiSecondes) {
        super(message);
        this.delaiSecondes = Math.max(1L, delaiSecondes);
    }

    public long getDelaiSecondes() {
        return delaiSecondes;
    }
}

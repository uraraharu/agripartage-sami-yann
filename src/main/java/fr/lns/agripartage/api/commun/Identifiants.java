package fr.lns.agripartage.api.commun;

import java.util.Objects;

/** Contrôles communs sur les identifiants reçus par l'API. */
public final class Identifiants {

    private Identifiants() {
    }

    /**
     * En modification, l'identifiant fait foi dans l'URL. S'il est aussi présent dans le corps,
     * il doit être identique : sinon la requête est ambiguë et refusée.
     */
    public static void verifierCoherence(String libelleAvecArticle, Object identifiantChemin, Object identifiantCorps) {
        if (identifiantCorps != null && !Objects.equals(identifiantChemin, identifiantCorps)) {
            throw new IllegalArgumentException(libelleAvecArticle + " du corps (" + identifiantCorps
                    + ") ne correspond pas à celui de l'URL (" + identifiantChemin + ")");
        }
    }
}

package fr.lns.agripartage.web.commun;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;

/**
 * Transmet l'identité à l'API : ajoute le jeton de l'utilisateur connecté à chaque appel.
 * La connexion elle-même est envoyée sans jeton : un ancien jeton expiré la ferait refuser.
 */
class TransmissionJeton implements ClientHttpRequestInterceptor {

    static final String CHEMIN_CONNEXION = "/api/connexion";

    @Override
    public ClientHttpResponse intercept(HttpRequest requete, byte[] corps, ClientHttpRequestExecution suite)
            throws IOException {
        Authentication connexion = SecurityContextHolder.getContext().getAuthentication();
        if (connexion != null && connexion.getPrincipal() instanceof UtilisateurConnecte utilisateur
                && !requete.getURI().getPath().endsWith(CHEMIN_CONNEXION)) {
            requete.getHeaders().setBearerAuth(utilisateur.jeton());
        }
        return suite.execute(requete, corps);
    }
}

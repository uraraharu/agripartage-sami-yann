package fr.lns.agripartage.web.commun;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;

/**
 * Propriétés {@code agripartage.api.*} : URL de base de l'API REST appelée par la couche web.
 * Contrôlée au démarrage : une URL absente ou invalide empêche l'application de démarrer.
 *
 * @param url URL absolue http(s) de l'API, sans le chemin {@code /api} (ex. {@code http://localhost:8080})
 */
@ConfigurationProperties(prefix = "agripartage.api")
public record ApiProprietes(String url) {

    private static final Set<String> SCHEMAS_AUTORISES = Set.of("http", "https");

    public ApiProprietes {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("La propriété agripartage.api.url (URL de l'API) doit être renseignée");
        }
        url = url.strip();
        verifierUrlAbsolue(url);
    }

    private static void verifierUrlAbsolue(String url) {
        try {
            URI uri = new URI(url);
            if (uri.getScheme() == null || !SCHEMAS_AUTORISES.contains(uri.getScheme().toLowerCase())
                    || uri.getHost() == null) {
                throw new IllegalArgumentException(messageUrlInvalide(url));
            }
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(messageUrlInvalide(url), e);
        }
    }

    private static String messageUrlInvalide(String url) {
        return "La propriété agripartage.api.url doit être une URL http ou https absolue : " + url;
    }
}

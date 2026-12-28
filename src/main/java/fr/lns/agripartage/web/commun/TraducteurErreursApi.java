package fr.lns.agripartage.web.commun;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.lns.agripartage.api.commun.ErreurReponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

/**
 * Traduit une réponse en erreur de l'API en {@link ErreurApiException}.
 * <ul>
 *   <li>4xx : le message de l'{@link ErreurReponse} est repris tel quel ; corps absent ou illisible → message générique ;</li>
 *   <li>401 : {@link NonAuthentifieException}, l'utilisateur doit se reconnecter ;</li>
 *   <li>5xx : message générique, le détail est journalisé côté serveur mais jamais affiché.</li>
 * </ul>
 */
public class TraducteurErreursApi implements RestClient.ResponseSpec.ErrorHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TraducteurErreursApi.class);

    static final String MESSAGE_ERREUR_SERVEUR =
            "Le service AgriPartage a rencontré une erreur. Réessayez plus tard ou contactez l'administrateur.";
    static final String PREFIXE_REQUETE_REFUSEE = "Requête refusée par le service AgriPartage (statut ";

    private final ObjectMapper lecteurJson;

    public TraducteurErreursApi(ObjectMapper lecteurJson) {
        this.lecteurJson = Objects.requireNonNull(lecteurJson, "Le lecteur JSON est obligatoire");
    }

    @Override
    public void handle(HttpRequest requete, ClientHttpResponse reponse) throws IOException {
        int statut = reponse.getStatusCode().value();
        if (!reponse.getStatusCode().is4xxClientError()) {
            LOG.warn("L'API a répondu {} à {} {}", statut, requete.getMethod(), requete.getURI());
            throw new ErreurApiException(statut, MESSAGE_ERREUR_SERVEUR);
        }
        String message = messageDe(reponse).orElse(PREFIXE_REQUETE_REFUSEE + statut + ")");
        if (statut == HttpStatus.UNAUTHORIZED.value()) {
            throw new NonAuthentifieException(message);
        }
        throw new ErreurApiException(statut, message);
    }

    /** Message de l'{@link ErreurReponse} contenue dans le corps, s'il est lisible et non vide. */
    private Optional<String> messageDe(ClientHttpResponse reponse) {
        try {
            byte[] corps = reponse.getBody().readAllBytes();
            if (corps.length == 0) {
                return Optional.empty();
            }
            ErreurReponse erreur = lecteurJson.readValue(corps, ErreurReponse.class);
            return Optional.ofNullable(erreur.message()).filter(message -> !message.isBlank());
        } catch (IOException e) {
            LOG.debug("Corps d'erreur de l'API illisible", e);
            return Optional.empty();
        }
    }
}

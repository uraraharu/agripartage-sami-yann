package fr.lns.agripartage.web.commun;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

/**
 * Page d'erreur des écrans web, pour les erreurs de l'API qu'un {@code VueController} ne traite pas
 * lui-même (un formulaire, lui, attrape l'{@link ErreurApiException} et se réaffiche avec le message).
 * <ul>
 *   <li>{@link ErreurApiException} 4xx → même statut (400, 404, 409), message de l'API affiché tel quel ;</li>
 *   <li>{@link ErreurApiException} 5xx → 502, message générique ;</li>
 *   <li>API injoignable ({@link ResourceAccessException}) → 503.</li>
 * </ul>
 * Les contrôleurs REST n'utilisent pas le client de l'API : ces exceptions ne les concernent pas.
 */
@ControllerAdvice
public class GestionnaireErreursVue {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreursVue.class);

    static final String VUE_ERREUR = "erreur";
    static final String MESSAGE_API_INJOIGNABLE =
            "Le service AgriPartage est momentanément injoignable. Réessayez dans quelques instants.";

    @ExceptionHandler(ErreurApiException.class)
    public ModelAndView erreurApi(ErreurApiException e) {
        HttpStatus statut = e.estErreurClient() ? statutOuMauvaiseRequete(e.getStatut()) : HttpStatus.BAD_GATEWAY;
        return pageErreur(statut, e.getMessage());
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ModelAndView apiInjoignable(ResourceAccessException e) {
        LOG.error("API injoignable : {}", e.getMessage());
        return pageErreur(HttpStatus.SERVICE_UNAVAILABLE, MESSAGE_API_INJOIGNABLE);
    }

    private static HttpStatus statutOuMauvaiseRequete(int statut) {
        HttpStatus connu = HttpStatus.resolve(statut);
        return connu != null ? connu : HttpStatus.BAD_REQUEST;
    }

    private static ModelAndView pageErreur(HttpStatus statut, String message) {
        return new ModelAndView(VUE_ERREUR,
                Map.of("statut", statut.value(), MessagesVue.ERREUR, message), statut);
    }
}

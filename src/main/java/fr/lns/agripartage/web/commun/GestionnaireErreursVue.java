package fr.lns.agripartage.web.commun;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

/**
 * Page d'erreur des écrans web, pour les erreurs qu'un {@code VueController} ne traite pas lui-même
 * (un formulaire, lui, attrape l'{@link ErreurApiException} et se réaffiche avec le message).
 * <ul>
 *   <li>{@link ErreurApiException} 4xx → même statut (400, 404, 409), message de l'API affiché tel quel ;</li>
 *   <li>{@link ErreurApiException} 5xx → 502, message générique ;</li>
 *   <li>{@link NonAuthentifieException} (401) → retour à la page de connexion ;</li>
 *   <li>API injoignable ({@link ResourceAccessException}) → 503 ;</li>
 *   <li>paramètre d'adresse illisible ou manquant (ex. {@code ?statut=XYZ}) → 400, nom du paramètre seulement.</li>
 * </ul>
 * Limité aux contrôleurs de la couche {@code web}, comme {@code GestionnaireErreurs} l'est à l'API : un
 * contrôleur REST ne renvoie jamais de page HTML. Les erreurs hors contrôleur (adresse inconnue, erreur
 * inattendue) sont affichées par le gabarit {@code templates/error.html} de Spring Boot.
 */
@ControllerAdvice(basePackages = "fr.lns.agripartage.web")
public class GestionnaireErreursVue {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreursVue.class);

    static final String VUE_ERREUR = "erreur";
    static final String REDIRECTION_SESSION_EXPIREE = "redirect:/connexion?expiree";
    static final String MESSAGE_API_INJOIGNABLE =
            "Le service AgriPartage est momentanément injoignable. Réessayez dans quelques instants.";
    static final String PREFIXE_PARAMETRE_INVALIDE = "Adresse invalide : la valeur du paramètre « ";
    static final String PREFIXE_PARAMETRE_MANQUANT = "Adresse incomplète : le paramètre « ";

    @ExceptionHandler(ErreurApiException.class)
    public ModelAndView erreurApi(ErreurApiException e) {
        HttpStatus statut = e.estErreurClient() ? statutOuMauvaiseRequete(e.getStatut()) : HttpStatus.BAD_GATEWAY;
        return pageErreur(statut, e.getMessage());
    }

    /** Jeton expiré ou refusé par l'API : la session du navigateur est fermée, puis retour à la connexion. */
    @ExceptionHandler(NonAuthentifieException.class)
    public String sessionExpiree(HttpServletRequest requete) throws ServletException {
        requete.logout();
        return REDIRECTION_SESSION_EXPIREE;
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ModelAndView apiInjoignable(ResourceAccessException e) {
        LOG.error("API injoignable : {}", e.getMessage());
        return pageErreur(HttpStatus.SERVICE_UNAVAILABLE, MESSAGE_API_INJOIGNABLE);
    }

    /** La valeur saisie n'est pas reprise dans le message : seul le nom du paramètre, connu du code, est affiché. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView parametreInvalide(MethodArgumentTypeMismatchException e) {
        LOG.debug("Paramètre d'adresse illisible : {}", e.getName(), e);
        return pageErreur(HttpStatus.BAD_REQUEST, PREFIXE_PARAMETRE_INVALIDE + e.getName() + " » n'est pas reconnue.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ModelAndView parametreManquant(MissingServletRequestParameterException e) {
        return pageErreur(HttpStatus.BAD_REQUEST, PREFIXE_PARAMETRE_MANQUANT + e.getParameterName() + " » est obligatoire.");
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

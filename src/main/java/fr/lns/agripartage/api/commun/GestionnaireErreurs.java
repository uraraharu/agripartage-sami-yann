package fr.lns.agripartage.api.commun;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduit les exceptions levées par les services et les entités en réponses HTTP.
 * <ul>
 *   <li>{@link RessourceIntrouvableException} → 404</li>
 *   <li>{@link AuthentificationRefuseeException} → 401</li>
 *   <li>{@link AccesRefuseException} → 403</li>
 *   <li>{@link IllegalArgumentException} (donnée invalide) → 400</li>
 *   <li>{@link IllegalStateException} (opération impossible dans l'état courant) → 409</li>
 * </ul>
 * Limité aux contrôleurs de la couche {@code api} : les écrans web ont leur propre gestionnaire
 * ({@code web.commun.GestionnaireErreursVue}) et ne doivent jamais recevoir de JSON.
 */
@RestControllerAdvice(basePackages = "fr.lns.agripartage.api")
public class GestionnaireErreurs {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreurs.class);

    static final String MESSAGE_REQUETE_ILLISIBLE =
            "Requête illisible : vérifiez le format JSON et les valeurs des champs";
    static final String MESSAGE_INTEGRITE =
            "Opération refusée : elle viole une contrainte d'intégrité des données";

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErreurReponse> introuvable(RessourceIntrouvableException e) {
        return reponse(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(AuthentificationRefuseeException.class)
    public ResponseEntity<ErreurReponse> authentificationRefusee(AuthentificationRefuseeException e) {
        return reponse(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(AccesRefuseException.class)
    public ResponseEntity<ErreurReponse> accesRefuse(AccesRefuseException e) {
        return reponse(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErreurReponse> donneeInvalide(IllegalArgumentException e) {
        return reponse(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErreurReponse> etatIncompatible(IllegalStateException e) {
        return reponse(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurReponse> requeteIllisible(HttpMessageNotReadableException e) {
        LOG.debug("Corps de requête illisible", e);
        return reponse(HttpStatus.BAD_REQUEST, MESSAGE_REQUETE_ILLISIBLE);
    }

    /** Le détail SQL est journalisé côté serveur mais jamais renvoyé au client. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErreurReponse> integrite(DataIntegrityViolationException e) {
        LOG.warn("Violation de contrainte d'intégrité : {}", e.getMostSpecificCause().getMessage());
        return reponse(HttpStatus.CONFLICT, MESSAGE_INTEGRITE);
    }

    private static ResponseEntity<ErreurReponse> reponse(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(new ErreurReponse(statut.value(), message));
    }
}

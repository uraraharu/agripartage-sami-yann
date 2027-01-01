package fr.lns.agripartage.api.securite;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.lns.agripartage.api.commun.ErreurReponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Refus de l'API au même format que ses autres erreurs ({@link ErreurReponse}) : 401 sans jeton valide, 403 interdit. */
class RefusAccesJson implements AuthenticationEntryPoint, AccessDeniedHandler {

    static final String MESSAGE_NON_AUTHENTIFIE = "Connexion requise : jeton absent, invalide ou expiré";
    static final String MESSAGE_INTERDIT = "Vous n'avez pas le droit d'effectuer cette opération";

    private final ObjectMapper json;

    RefusAccesJson(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest requete, HttpServletResponse reponse, AuthenticationException e)
            throws IOException {
        reponse.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        ecrire(reponse, HttpStatus.UNAUTHORIZED, MESSAGE_NON_AUTHENTIFIE);
    }

    @Override
    public void handle(HttpServletRequest requete, HttpServletResponse reponse, AccessDeniedException e)
            throws IOException {
        ecrire(reponse, HttpStatus.FORBIDDEN, MESSAGE_INTERDIT);
    }

    private void ecrire(HttpServletResponse reponse, HttpStatus statut, String message) throws IOException {
        reponse.setStatus(statut.value());
        reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
        reponse.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(reponse.getOutputStream(), new ErreurReponse(statut.value(), message));
    }
}

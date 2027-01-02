package fr.lns.agripartage.api.connexion;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seul point de l'API accessible sans jeton : il sert à en obtenir un. */
@RestController
@RequestMapping(ConnexionController.CHEMIN)
public class ConnexionController {

    public static final String CHEMIN = "/api/connexion";

    private final ConnexionService service;

    public ConnexionController(ConnexionService service) {
        this.service = service;
    }

    @PostMapping
    public JetonDTO connecter(@RequestBody DemandeConnexionDTO demande, HttpServletRequest requete) {
        return service.connecter(demande, requete.getRemoteAddr());
    }
}

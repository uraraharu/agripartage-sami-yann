package fr.lns.agripartage.web.connexion;

import fr.lns.agripartage.web.commun.MessagesVue;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/** Page de connexion. L'envoi du formulaire et la déconnexion sont traités par Spring Security. */
@Controller
public class ConnexionVueController {

    static final String CHEMIN = "/connexion";
    static final String VUE = "connexion";
    static final String ERREUR = "erreur";
    static final String BLOQUE = "bloque";
    static final String INDISPONIBLE = "indisponible";
    static final String EXPIREE = "expiree";
    static final String DECONNECTE = "deconnecte";

    static final String MESSAGE_REFUS = "Identifiant ou mot de passe incorrect.";
    static final String MESSAGE_BLOQUE = "Trop de tentatives de connexion. Réessayez dans 15 minutes.";
    static final String MESSAGE_INDISPONIBLE =
            "La connexion est momentanément impossible. Réessayez dans quelques instants.";
    static final String MESSAGE_EXPIREE = "Votre session a expiré, reconnectez-vous.";
    static final String MESSAGE_DECONNECTE = "Vous êtes déconnecté.";

    private static final Map<String, String> ERREURS = Map.of(
            ERREUR, MESSAGE_REFUS,
            BLOQUE, MESSAGE_BLOQUE,
            INDISPONIBLE, MESSAGE_INDISPONIBLE,
            EXPIREE, MESSAGE_EXPIREE);

    @GetMapping(CHEMIN)
    public String afficher(@RequestParam Map<String, String> parametres, Model modele) {
        parametres.keySet().stream()
                .filter(ERREURS::containsKey)
                .findFirst()
                .ifPresent(nom -> modele.addAttribute(MessagesVue.ERREUR, ERREURS.get(nom)));
        if (parametres.containsKey(DECONNECTE)) {
            modele.addAttribute(MessagesVue.SUCCES, MESSAGE_DECONNECTE);
        }
        return VUE;
    }
}

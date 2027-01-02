package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.commun.UtilisateurConnecte;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;

/** Écran de changement de mot de passe de l'utilisateur connecté (tâche S4). */
@Controller
@RequestMapping(MotDePasseVueController.CHEMIN)
public class MotDePasseVueController {

    public static final String CHEMIN = "/mon-compte/mot-de-passe";
    static final String VUE = "compte/mot-de-passe";
    static final String MESSAGE_CONFIRMATION_DIFFERENTE =
            "La confirmation ne correspond pas au nouveau mot de passe.";
    static final String MESSAGE_SUCCES = "Votre mot de passe a été modifié.";

    private final CompteClientApi client;
    private final HttpSessionSecurityContextRepository session = new HttpSessionSecurityContextRepository();

    public MotDePasseVueController(CompteClientApi client) {
        this.client = client;
    }

    @GetMapping
    public String afficher() {
        return VUE;
    }

    @PostMapping
    public String modifier(@RequestParam String motDePasseActuel,
                           @RequestParam String nouveauMotDePasse,
                           @RequestParam String confirmationMotDePasse,
                           Model modele,
                           RedirectAttributes flash,
                           HttpServletRequest requete,
                           HttpServletResponse reponse) {
        if (!Objects.equals(nouveauMotDePasse, confirmationMotDePasse)) {
            modele.addAttribute(MessagesVue.ERREUR, MESSAGE_CONFIRMATION_DIFFERENTE);
            return VUE;
        }
        try {
            client.changerMotDePasse(motDePasseActuel, nouveauMotDePasse);
            retirerBanniere(requete, reponse);
            flash.addFlashAttribute(MessagesVue.SUCCES, MESSAGE_SUCCES);
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            if (!e.estErreurClient()) {
                throw e;
            }
            modele.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return VUE;
        }
    }

    /** Met à jour l'utilisateur gardé en session : son mot de passe n'est plus provisoire. */
    private void retirerBanniere(HttpServletRequest requete, HttpServletResponse reponse) {
        Authentication connexion = SecurityContextHolder.getContext().getAuthentication();
        if (connexion == null || !(connexion.getPrincipal() instanceof UtilisateurConnecte utilisateur)) {
            return;
        }
        UsernamePasswordAuthenticationToken nouvelle = UsernamePasswordAuthenticationToken.authenticated(
                utilisateur.avecMotDePasseChoisi(), null, connexion.getAuthorities());
        nouvelle.setDetails(connexion.getDetails());
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(nouvelle);
        SecurityContextHolder.setContext(contexte);
        session.saveContext(contexte, requete, reponse);
    }
}

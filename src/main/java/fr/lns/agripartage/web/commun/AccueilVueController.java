package fr.lns.agripartage.web.commun;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Page d'accueil de l'interface web. Le tableau de bord viendra la remplacer (tâche W10). */
@Controller
public class AccueilVueController {

    static final String VUE_ACCUEIL = "accueil";

    @GetMapping("/")
    public String accueil() {
        return VUE_ACCUEIL;
    }
}

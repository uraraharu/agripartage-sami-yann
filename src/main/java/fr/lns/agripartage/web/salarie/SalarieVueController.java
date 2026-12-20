package fr.lns.agripartage.web.salarie;

import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.SalarieDTO;
import fr.lns.agripartage.api.salarie.TauxHoraireDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Contrôleur web des salariés : fiches, poste, aptitude à conduire et taux horaires par année (RG36, RG37).
 */
@Controller
@RequestMapping(SalarieVueController.CHEMIN)
public class SalarieVueController {

    static final String CHEMIN = "/salaries";

    private final SalarieClientApi clientApi;

    public SalarieVueController(SalarieClientApi clientApi) {
        this.clientApi = clientApi;
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("salaries", clientApi.lister());
        return "salaries/liste";
    }

    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        model.addAttribute("salarie", new FormulaireSalarie());
        model.addAttribute("postes", Poste.values());
        model.addAttribute("creation", true);
        return "salaries/formulaire";
    }

    @PostMapping
    public String creer(@ModelAttribute("salarie") FormulaireSalarie formulaire,
                        RedirectAttributes redirection,
                        Model model) {
        try {
            SalarieDTO cree = clientApi.creer(formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le salarié " + cree.prenom() + " " + cree.nom() + " (" + cree.matricule() + ") a été créé.");
            return "redirect:" + CHEMIN + "/" + cree.matricule();
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            model.addAttribute("postes", Poste.values());
            model.addAttribute("creation", true);
            return "salaries/formulaire";
        }
    }

    @GetMapping("/{matricule}")
    public String detail(@PathVariable String matricule, Model model) {
        chargerDetail(matricule, model, new FormulaireTauxHoraire());
        return "salaries/detail";
    }

    @GetMapping("/{matricule}/modifier")
    public String formulaireModification(@PathVariable String matricule, Model model) {
        SalarieDTO salarie = clientApi.trouver(matricule);
        model.addAttribute("salarie", FormulaireSalarie.depuis(salarie));
        model.addAttribute("postes", Poste.values());
        model.addAttribute("creation", false);
        return "salaries/formulaire";
    }

    @PostMapping("/{matricule}")
    public String modifier(@PathVariable String matricule,
                           @ModelAttribute("salarie") FormulaireSalarie formulaire,
                           RedirectAttributes redirection,
                           Model model) {
        formulaire.setMatricule(matricule);
        try {
            SalarieDTO modifie = clientApi.modifier(matricule, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le salarié " + modifie.prenom() + " " + modifie.nom() + " a été modifié.");
            return "redirect:" + CHEMIN + "/" + matricule;
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            model.addAttribute("postes", Poste.values());
            model.addAttribute("creation", false);
            return "salaries/formulaire";
        }
    }

    @PostMapping("/{matricule}/supprimer")
    public String supprimer(@PathVariable String matricule, RedirectAttributes redirection) {
        try {
            clientApi.supprimer(matricule);
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Le salarié " + matricule + " a été supprimé.");
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
            return "redirect:" + CHEMIN + "/" + matricule;
        }
    }

    // ---------- Taux horaires annuels (RG36) ----------

    @PostMapping("/{matricule}/taux")
    public String ajouterTauxHoraire(@PathVariable String matricule,
                                     @ModelAttribute("nouveauTaux") FormulaireTauxHoraire formulaire,
                                     RedirectAttributes redirection,
                                     Model model) {
        try {
            TauxHoraireDTO ajoute = clientApi.ajouterTauxHoraire(matricule, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le taux horaire " + ajoute.annee() + " (" + ajoute.tauxHoraire() + " € HT/h) a été enregistré.");
            return "redirect:" + CHEMIN + "/" + matricule;
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            chargerDetail(matricule, model, formulaire);
            return "salaries/detail";
        }
    }

    @GetMapping("/{matricule}/taux/{annee}/modifier")
    public String formulaireModificationTaux(@PathVariable String matricule,
                                             @PathVariable int annee,
                                             Model model) {
        SalarieDTO salarie = clientApi.trouver(matricule);
        TauxHoraireDTO taux = clientApi.trouverTauxHoraire(matricule, annee);
        model.addAttribute("salarie", salarie);
        model.addAttribute("taux", FormulaireTauxHoraire.depuis(taux));
        return "salaries/formulaire-taux";
    }

    @PostMapping("/{matricule}/taux/{annee}")
    public String modifierTauxHoraire(@PathVariable String matricule,
                                      @PathVariable int annee,
                                      @ModelAttribute("taux") FormulaireTauxHoraire formulaire,
                                      RedirectAttributes redirection,
                                      Model model) {
        formulaire.setAnnee(annee);
        try {
            TauxHoraireDTO modifie = clientApi.modifierTauxHoraire(matricule, annee, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le taux horaire " + annee + " a été corrigé à " + modifie.tauxHoraire() + " € HT/h.");
            return "redirect:" + CHEMIN + "/" + matricule;
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            model.addAttribute("salarie", clientApi.trouver(matricule));
            return "salaries/formulaire-taux";
        }
    }

    private void chargerDetail(String matricule, Model model, FormulaireTauxHoraire formulaire) {
        model.addAttribute("salarie", clientApi.trouver(matricule));
        model.addAttribute("tauxHoraires", clientApi.listerTauxHoraires(matricule));
        model.addAttribute("nouveauTaux", formulaire);
    }
}

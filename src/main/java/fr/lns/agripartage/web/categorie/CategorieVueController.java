package fr.lns.agripartage.web.categorie;

import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.categorie.TarifDTO;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Contrôleur web des catégories et de leurs tarifs annuels (RG16 à RG19).
 * <ul>
 *   <li>RG16 : le tarif est saisi sur la catégorie, jamais sur un matériel ;</li>
 *   <li>RG17 : l'unité de facturation est choisie à la création, puis affichée sans être modifiable ;</li>
 *   <li>RG18 : un tarif par année ; l'API refuse une année déjà tarifée (409), message affiché ;</li>
 *   <li>RG19 : tous les tarifs restent affichés (historique), aucun n'est supprimable depuis l'écran.</li>
 * </ul>
 */
@Controller
@RequestMapping(CategorieVueController.CHEMIN)
public class CategorieVueController {

    static final String CHEMIN = "/categories";
    static final String VUE_LISTE = "categories/liste";
    static final String VUE_FORMULAIRE = "categories/formulaire";
    static final String VUE_DETAIL = "categories/detail";

    private final CategorieClientApi clientApi;

    public CategorieVueController(CategorieClientApi clientApi) {
        this.clientApi = clientApi;
    }

    @ModelAttribute("unites")
    public UniteFacturation[] unites() {
        return UniteFacturation.values();
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("categories", clientApi.lister());
        return VUE_LISTE;
    }

    @GetMapping("/nouvelle")
    public String formulaireCreation(Model model) {
        model.addAttribute("categorie", new FormulaireCategorie());
        model.addAttribute("creation", true);
        return VUE_FORMULAIRE;
    }

    @PostMapping
    public String creer(@ModelAttribute("categorie") FormulaireCategorie formulaire,
                        RedirectAttributes redirection, Model model) {
        try {
            CategorieDTO creee = clientApi.creer(formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "La catégorie « " + creee.libelle() + " » a été créée. Saisissez maintenant son tarif annuel.");
            return redirectionFiche(creee.id());
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            model.addAttribute("creation", true);
            return VUE_FORMULAIRE;
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        List<TarifDTO> tarifs = clientApi.listerTarifs(id);
        FormulaireTarif nouveauTarif = new FormulaireTarif();
        nouveauTarif.setAnnee(anneeSuivante(tarifs));
        return afficherFiche(id, tarifs, nouveauTarif, model);
    }

    @GetMapping("/{id}/modifier")
    public String formulaireModification(@PathVariable Integer id, Model model) {
        model.addAttribute("categorie", FormulaireCategorie.depuis(clientApi.trouver(id)));
        model.addAttribute("creation", false);
        return VUE_FORMULAIRE;
    }

    /** Seul le libellé change : l'unité du formulaire est celle de la catégorie (champ non modifiable, RG17). */
    @PostMapping("/{id}")
    public String modifier(@PathVariable Integer id,
                           @ModelAttribute("categorie") FormulaireCategorie formulaire,
                           RedirectAttributes redirection, Model model) {
        formulaire.setId(id);
        try {
            CategorieDTO modifiee = clientApi.modifier(id, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "La catégorie « " + modifiee.libelle() + " » a été modifiée.");
            return redirectionFiche(id);
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            model.addAttribute("creation", false);
            return VUE_FORMULAIRE;
        }
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id, RedirectAttributes redirection) {
        try {
            clientApi.supprimer(id);
            redirection.addFlashAttribute(MessagesVue.SUCCES, "La catégorie a été supprimée.");
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
            return redirectionFiche(id);
        }
    }

    /** RG18 : ajoute le tarif voté pour une année ; en cas de refus, la fiche est réaffichée avec la saisie. */
    @PostMapping("/{id}/tarifs")
    public String ajouterTarif(@PathVariable Integer id,
                               @ModelAttribute("nouveauTarif") FormulaireTarif formulaire,
                               RedirectAttributes redirection, Model model) {
        try {
            TarifDTO ajoute = clientApi.ajouterTarif(id, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le tarif " + ajoute.annee() + " a été enregistré.");
            return redirectionFiche(id);
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return afficherFiche(id, clientApi.listerTarifs(id), formulaire, model);
        }
    }

    /** Corrige le prix voté pour une année (l'année et la catégorie ne changent pas). */
    @PostMapping("/{id}/tarifs/{annee}")
    public String modifierTarif(@PathVariable Integer id, @PathVariable int annee,
                                @RequestParam(required = false) BigDecimal prixUnitaire,
                                RedirectAttributes redirection) {
        try {
            clientApi.modifierTarif(id, annee, new TarifDTO(annee, prixUnitaire));
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Le tarif " + annee + " a été corrigé.");
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return redirectionFiche(id);
    }

    private String afficherFiche(Integer id, List<TarifDTO> tarifs, FormulaireTarif nouveauTarif, Model model) {
        model.addAttribute("categorie", clientApi.trouver(id));
        model.addAttribute("tarifs", tarifs);
        model.addAttribute("nouveauTarif", nouveauTarif);
        return VUE_DETAIL;
    }

    /** Année proposée pour le prochain tarif : celle qui suit le dernier tarif voté, ou aucune s'il n'y en a pas. */
    static Integer anneeSuivante(List<TarifDTO> tarifs) {
        return tarifs.stream()
                .map(TarifDTO::annee)
                .filter(annee -> annee != null)
                .max(Integer::compareTo)
                .map(annee -> annee + 1)
                .orElse(null);
    }

    private static String redirectionFiche(Integer id) {
        return "redirect:" + CHEMIN + "/" + id;
    }
}

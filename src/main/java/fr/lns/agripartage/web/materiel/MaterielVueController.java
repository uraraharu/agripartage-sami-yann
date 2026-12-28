package fr.lns.agripartage.web.materiel;

import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.materiel.CoutEntretienDTO;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.MaterielDTO;
import fr.lns.agripartage.api.materiel.TypeMateriel;
import fr.lns.agripartage.web.categorie.CategorieClientApi;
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

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Contrôleur web du parc de matériel (RG7 à RG15) : liste filtrable par état, création d'un automoteur ou d'un
 * outil attelé, fiche (état, responsable, coût d'entretien annuel), modification, changement d'état, suppression.
 * <p>
 * Le responsable est saisi par son identifiant de personne (comme le demandeur des réservations, W4) : les écrans
 * des personnes (W2) ne sont pas encore faits.
 */
@Controller
@RequestMapping(MaterielVueController.CHEMIN)
public class MaterielVueController {

    static final String CHEMIN = "/materiels";
    static final String VUE_LISTE = "materiels/liste";
    static final String VUE_FORMULAIRE = "materiels/formulaire";
    static final String VUE_DETAIL = "materiels/detail";

    /** Pastille de chaque état, avec les classes CSS existantes (vert, jaune, rouge, gris). */
    private static final Map<EtatMateriel, String> CLASSES_ETAT = Map.of(
            EtatMateriel.DISPONIBLE, "badge-confirmee",
            EtatMateriel.EN_REVISION, "badge-demandee",
            EtatMateriel.EN_PANNE, "badge-conflit",
            EtatMateriel.REFORME, "badge-annulee");

    private final MaterielClientApi clientApi;
    private final CategorieClientApi categorieClientApi;
    private final Clock horloge;

    public MaterielVueController(MaterielClientApi clientApi, CategorieClientApi categorieClientApi, Clock horloge) {
        this.clientApi = clientApi;
        this.categorieClientApi = categorieClientApi;
        this.horloge = horloge;
    }

    @ModelAttribute("etats")
    public EtatMateriel[] etats() {
        return EtatMateriel.values();
    }

    @ModelAttribute("classesEtat")
    public Map<EtatMateriel, String> classesEtat() {
        return CLASSES_ETAT;
    }

    @GetMapping
    public String lister(@RequestParam(required = false) EtatMateriel etat, Model model) {
        model.addAttribute("materiels", clientApi.lister(etat));
        model.addAttribute("etat", etat);
        model.addAttribute("libellesCategories", libellesCategories());
        return VUE_LISTE;
    }

    /** Le type (RG9) est choisi avant le formulaire : seuls les champs de la famille sont affichés. */
    @GetMapping("/nouveau")
    public String formulaireCreation(@RequestParam(defaultValue = "AUTOMOTEUR") TypeMateriel type, Model model) {
        FormulaireMateriel formulaire = new FormulaireMateriel();
        formulaire.setType(type);
        return afficherFormulaire(formulaire, true, model);
    }

    @PostMapping
    public String creer(@ModelAttribute("materiel") FormulaireMateriel formulaire,
                        RedirectAttributes redirection, Model model) {
        try {
            MaterielDTO cree = clientApi.creer(formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le matériel " + cree.numInventaire() + " a été ajouté au parc.");
            return redirectionFiche(cree.numInventaire());
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return afficherFormulaire(formulaire, true, model);
        }
    }

    /** Fiche du matériel avec son coût d'entretien pour l'année demandée (l'année en cours par défaut). */
    @GetMapping("/{numInventaire}")
    public String detail(@PathVariable String numInventaire, @RequestParam(required = false) Integer annee,
                         Model model) {
        MaterielDTO materiel = clientApi.trouver(numInventaire);
        int anneeCout = annee != null ? annee : LocalDate.now(horloge).getYear();
        model.addAttribute("materiel", materiel);
        model.addAttribute("categorie", categorieClientApi.trouver(materiel.idCategorie()));
        model.addAttribute("annee", anneeCout);
        try {
            CoutEntretienDTO cout = clientApi.coutEntretien(numInventaire, anneeCout);
            model.addAttribute("coutEntretien", cout.montant());
        } catch (ErreurApiException e) {
            model.addAttribute("erreurCout", e.getMessage());
        }
        return VUE_DETAIL;
    }

    @GetMapping("/{numInventaire}/modifier")
    public String formulaireModification(@PathVariable String numInventaire, Model model) {
        return afficherFormulaire(FormulaireMateriel.depuis(clientApi.trouver(numInventaire)), false, model);
    }

    @PostMapping("/{numInventaire}")
    public String modifier(@PathVariable String numInventaire,
                           @ModelAttribute("materiel") FormulaireMateriel formulaire,
                           RedirectAttributes redirection, Model model) {
        formulaire.setNumInventaire(numInventaire);
        try {
            clientApi.modifier(numInventaire, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Le matériel " + numInventaire + " a été modifié.");
            return redirectionFiche(numInventaire);
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return afficherFormulaire(formulaire, false, model);
        }
    }

    /** RG12, RG13 : change l'état ; la réforme est définitive (refus de l'API affiché sur la fiche). */
    @PostMapping("/{numInventaire}/etat")
    public String changerEtat(@PathVariable String numInventaire, @RequestParam EtatMateriel etat,
                              RedirectAttributes redirection) {
        try {
            clientApi.changerEtat(numInventaire, etat);
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le matériel " + numInventaire + " est maintenant « " + etat.getLibelle() + " ».");
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return redirectionFiche(numInventaire);
    }

    @PostMapping("/{numInventaire}/supprimer")
    public String supprimer(@PathVariable String numInventaire, RedirectAttributes redirection) {
        try {
            clientApi.supprimer(numInventaire);
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Le matériel " + numInventaire + " a été supprimé.");
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
            return redirectionFiche(numInventaire);
        }
    }

    private String afficherFormulaire(FormulaireMateriel formulaire, boolean creation, Model model) {
        model.addAttribute("materiel", formulaire);
        model.addAttribute("creation", creation);
        model.addAttribute("categories", categorieClientApi.lister());
        return VUE_FORMULAIRE;
    }

    private Map<Integer, String> libellesCategories() {
        List<CategorieDTO> categories = categorieClientApi.lister();
        return categories.stream().collect(Collectors.toMap(CategorieDTO::id, CategorieDTO::libelle,
                (premier, second) -> premier));
    }

    private static String redirectionFiche(String numInventaire) {
        return "redirect:" + CHEMIN + "/" + numInventaire;
    }
}
